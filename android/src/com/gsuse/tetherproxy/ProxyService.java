package com.gsuse.tetherproxy;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.drawable.Icon;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;

public class ProxyService extends Service {

    public static final String ACTION_START = "com.gsuse.tetherproxy.action.START";
    public static final String ACTION_STOP = "com.gsuse.tetherproxy.action.STOP";
    public static final String ACTION_STATE_CHANGED = "com.gsuse.tetherproxy.action.STATE_CHANGED";
    public static final String EXTRA_PORT = "port";
    public static final String PREFS = "tetherproxy_prefs";
    public static final String PREF_PORT = "port";

    private static final String TAG = "Puente";
    private static final String CHANNEL_ID = "proxy_service";
    private static final int NOTIFICATION_ID = 1001;

    private static volatile boolean running = false;
    private static volatile int activePort = 8080;
    private static volatile List<String> activeAddresses = Collections.emptyList();
    private static volatile String lastError = null;

    private ProxyServer server;
    private PowerManager.WakeLock wakeLock;
    private WifiManager.WifiLock wifiLock;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable addressRefresher = new Runnable() {
        @Override
        public void run() {
            if (!running) {
                return;
            }
            try {
                List<String> now = getLocalIpv4Addresses();
                if (!now.equals(activeAddresses)) {
                    activeAddresses = now;
                    updateNotification();
                    notifyStateChanged();
                }
            } catch (RuntimeException e) {
                Log.w(TAG, "No se pudieron refrescar las IPs: " + e.getMessage());
            }
            handler.postDelayed(this, 2500);
        }
    };

    public static boolean isRunning() {
        return running;
    }

    public static int getActivePort() {
        return activePort;
    }

    public static List<String> getActiveAddresses() {
        return activeAddresses;
    }

    public static String getLastError() {
        return lastError;
    }

    public static void clearLastError() {
        lastError = null;
    }

    public static List<String> getLocalIpv4Addresses() {
        final List<String[]> found = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> nis = NetworkInterface.getNetworkInterfaces();
            while (nis != null && nis.hasMoreElements()) {
                NetworkInterface ni = nis.nextElement();
                try {
                    if (!ni.isUp() || ni.isLoopback()) {
                        continue;
                    }
                } catch (Exception e) {
                    continue;
                }
                String name = ni.getName() == null ? "" : ni.getName().toLowerCase(Locale.ROOT);
                if (name.startsWith("rmnet") || name.startsWith("ccmni") || name.startsWith("pdp")
                        || name.startsWith("dummy") || name.startsWith("tun") || name.startsWith("ppp")
                        || name.startsWith("sit") || name.startsWith("ip6tnl") || name.startsWith("gre")
                        || name.startsWith("ifb")) {
                    continue;
                }
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress a = addrs.nextElement();
                    if (a instanceof Inet4Address && !a.isLoopbackAddress()) {
                        String ip = a.getHostAddress();
                        if (ip != null && !ip.startsWith("127.") && !ip.startsWith("169.254.")) {
                            found.add(new String[]{name, ip});
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        Collections.sort(found, new Comparator<String[]>() {
            @Override
            public int compare(String[] a, String[] b) {
                int pa = priority(a[0]);
                int pb = priority(b[0]);
                if (pa != pb) {
                    return pa - pb;
                }
                int c = a[0].compareTo(b[0]);
                return c != 0 ? c : a[1].compareTo(b[1]);
            }
        });
        List<String> out = new ArrayList<>();
        for (String[] f : found) {
            if (!out.contains(f[1])) {
                out.add(f[1]);
            }
        }
        return out;
    }

    private static int priority(String name) {
        if (name.startsWith("ap") || name.contains("swlan") || name.startsWith("wlan1")
                || name.startsWith("wlan2") || name.contains("softap") || name.startsWith("rndis")
                || name.startsWith("usb") || name.startsWith("eth")) {
            return 0;
        }
        return 1;
    }

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : null;
        if (ACTION_STOP.equals(action)) {
            stopProxyAndSelf();
            return START_NOT_STICKY;
        }

        int port;
        if (intent != null && intent.hasExtra(EXTRA_PORT)) {
            port = intent.getIntExtra(EXTRA_PORT, 8080);
        } else {
            SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
            port = prefs.getInt(PREF_PORT, 8080);
        }
        if (port < 1024 || port > 65535) {
            port = 8080;
        }

        if (running) {
            updateNotification();
            notifyStateChanged();
            return START_STICKY;
        }

        final int startPort = port;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt(PREF_PORT, startPort).apply();
        Context lc = LocaleHelper.wrap(this);
        startForegroundCompat(buildNotification(
                lc.getString(R.string.notif_starting_title),
                lc.getString(R.string.notif_starting_text), null));

        acquireLocks();
        lastError = null;
        activePort = startPort;
        try {
            ProxyServer s = new ProxyServer("0.0.0.0", startPort, new ProxyServer.Listener() {
                @Override
                public void onLog(String message) {
                    Log.i(TAG, message);
                }
            });
            s.start();
            server = s;
            running = true;
            activeAddresses = getLocalIpv4Addresses();
            handler.removeCallbacks(addressRefresher);
            handler.postDelayed(addressRefresher, 2500);
            updateNotification();
            notifyStateChanged();
        } catch (Exception e) {
            Log.e(TAG, "No se pudo iniciar el proxy", e);
            running = false;
            activeAddresses = Collections.emptyList();
            lastError = LocaleHelper.wrap(this).getString(R.string.error_port_busy, startPort);
            releaseLocks();
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
            notifyStateChanged();
            return START_NOT_STICKY;
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(addressRefresher);
        running = false;
        activeAddresses = Collections.emptyList();
        if (server != null) {
            try {
                server.stop();
            } catch (Exception ignored) {
            }
            server = null;
        }
        releaseLocks();
        super.onDestroy();
    }

    private void stopProxyAndSelf() {
        handler.removeCallbacks(addressRefresher);
        running = false;
        activeAddresses = Collections.emptyList();
        if (server != null) {
            try {
                server.stop();
            } catch (Exception ignored) {
            }
            server = null;
        }
        releaseLocks();
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
        notifyStateChanged();
    }

    private void notifyStateChanged() {
        try {
            sendBroadcast(new Intent(ACTION_STATE_CHANGED).setPackage(getPackageName()));
        } catch (RuntimeException ignored) {
        }
    }

    private void acquireLocks() {
        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm != null && wakeLock == null) {
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Puente:proxy");
                wakeLock.setReferenceCounted(false);
                wakeLock.acquire();
            }
        } catch (Exception e) {
            Log.w(TAG, "WakeLock no disponible: " + e.getMessage());
        }
        try {
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
            if (wm != null && wifiLock == null) {
                wifiLock = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "Puente:wifi");
                wifiLock.setReferenceCounted(false);
                wifiLock.acquire();
            }
        } catch (Exception e) {
            Log.w(TAG, "WifiLock no disponible: " + e.getMessage());
        }
    }

    private void releaseLocks() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) {
                wakeLock.release();
            }
        } catch (Exception ignored) {
        }
        wakeLock = null;
        try {
            if (wifiLock != null && wifiLock.isHeld()) {
                wifiLock.release();
            }
        } catch (Exception ignored) {
        }
        wifiLock = null;
    }

    private void startForegroundCompat(Notification notification) {
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private void updateNotification() {
        if (!running) {
            return;
        }
        Context lc = LocaleHelper.wrap(this);
        List<String> addrs = activeAddresses;
        String text;
        String big;
        if (addrs.isEmpty()) {
            text = lc.getString(R.string.notif_no_network, activePort);
            big = lc.getString(R.string.notif_no_network_big);
        } else {
            StringBuilder details = new StringBuilder();
            for (int i = 0; i < addrs.size(); i++) {
                if (i > 0) {
                    details.append('\n');
                }
                String base = "http://" + addrs.get(i) + ":" + activePort;
                details.append("HTTP_PROXY=").append(base).append('\n');
                details.append("HTTPS_PROXY=").append(base);
            }
            text = "http://" + addrs.get(0) + ":" + activePort;
            big = details.toString();
        }
        startForegroundCompat(buildNotification(lc.getString(R.string.notif_active_title), text, big));
    }

    private Notification buildNotification(String title, String text, String bigText) {
        Context lc = LocaleHelper.wrap(this);
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, lc.getString(R.string.notif_channel_name), NotificationManager.IMPORTANCE_LOW);
            ch.setDescription(lc.getString(R.string.notif_channel_desc));
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }

        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentPI = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent stop = new Intent(this, ProxyService.class).setAction(ACTION_STOP);
        PendingIntent stopPI = PendingIntent.getService(this, 1, stop,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_proxy)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(bigText != null ? bigText : text))
                .setContentIntent(contentPI)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(Notification.CATEGORY_SERVICE)
                .addAction(new Notification.Action.Builder(
                        Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel),
                        lc.getString(R.string.notif_stop), stopPI).build());
        return b.build();
    }
}
