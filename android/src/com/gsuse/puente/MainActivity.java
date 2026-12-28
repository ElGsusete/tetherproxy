package com.gsuse.puente;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class MainActivity extends Activity {

    private static final int REQ_NOTIFICATIONS = 10;

    private EditText portEdit;
    private View statusDot;
    private TextView statusTitle;
    private TextView statusPill;
    private TextView statusDetail;
    private TextView toggleButton;
    private TextView configText;
    private TextView batteryButton;
    private SharedPreferences prefs;
    private boolean receiverRegistered = false;
    private int pendingStartPort = -1;

    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refreshUi();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        if (Build.VERSION.SDK_INT >= 26) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }

        prefs = getSharedPreferences(ProxyService.PREFS, MODE_PRIVATE);
        portEdit = findViewById(R.id.portEdit);
        statusDot = findViewById(R.id.statusDot);
        statusTitle = findViewById(R.id.statusTitle);
        statusPill = findViewById(R.id.statusPill);
        statusDetail = findViewById(R.id.statusDetail);
        toggleButton = findViewById(R.id.toggleButton);
        configText = findViewById(R.id.configText);
        batteryButton = findViewById(R.id.batteryButton);

        portEdit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(5)});
        portEdit.setText(String.valueOf(prefs.getInt(ProxyService.PREF_PORT, 8080)));
        portEdit.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (!ProxyService.isRunning()) {
                    refreshUi();
                }
            }
        });

        toggleButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onToggleClicked();
            }
        });
        batteryButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBatteryClicked();
            }
        });
        refreshUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!receiverRegistered) {
            IntentFilter filter = new IntentFilter(ProxyService.ACTION_STATE_CHANGED);
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(stateReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(stateReceiver, filter);
            }
            receiverRegistered = true;
        }
        refreshUi();
    }

    @Override
    protected void onPause() {
        if (receiverRegistered) {
            try {
                unregisterReceiver(stateReceiver);
            } catch (IllegalArgumentException ignored) {
            }
            receiverRegistered = false;
        }
        super.onPause();
    }

    private int parsePort() {
        String s = portEdit.getText().toString().trim();
        if (s.isEmpty()) {
            return -1;
        }
        try {
            int p = Integer.parseInt(s);
            return (p >= 1024 && p <= 65535) ? p : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void onToggleClicked() {
        if (ProxyService.isRunning()) {
            startService(new Intent(this, ProxyService.class).setAction(ProxyService.ACTION_STOP));
            return;
        }
        int port = parsePort();
        if (port < 0) {
            Toast.makeText(this, "Puerto no válido (1024–65535)", Toast.LENGTH_SHORT).show();
            return;
        }
        prefs.edit().putInt(ProxyService.PREF_PORT, port).apply();
        ProxyService.clearLastError();
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            pendingStartPort = port;
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATIONS);
            return;
        }
        startProxyService(port);
    }

    private void startProxyService(int port) {
        Intent i = new Intent(this, ProxyService.class)
                .setAction(ProxyService.ACTION_START)
                .putExtra(ProxyService.EXTRA_PORT, port);
        startForegroundService(i);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIFICATIONS && pendingStartPort > 0) {
            int port = pendingStartPort;
            pendingStartPort = -1;
            startProxyService(port);
        }
    }

    private void onBatteryClicked() {
        if (isIgnoringBattery()) {
            Toast.makeText(this, "Ya está sin restricciones de batería", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            } catch (Exception e2) {
                Toast.makeText(this,
                        "Ajustes > Batería > Puente > Sin restricciones",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    private boolean isIgnoringBattery() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        return pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    private void refreshUi() {
        boolean running = ProxyService.isRunning();
        int port = running ? ProxyService.getActivePort() : parsePort();
        int previewPort = port > 0 ? port : prefs.getInt(ProxyService.PREF_PORT, 8080);

        if (running) {
            statusDot.setBackgroundResource(R.drawable.dot_on);
            statusTitle.setText("Proxy activo");
            statusPill.setText("ACTIVO");
            statusPill.setBackgroundResource(R.drawable.pill_on);
            statusPill.setTextColor(getColor(R.color.green_text));
            statusDetail.setText("Escuchando en el puerto " + ProxyService.getActivePort()
                    + ". Puedes cerrar esta pantalla: sigue en segundo plano.");
            statusDetail.setTextColor(getColor(R.color.muted));
            toggleButton.setText("Detener proxy");
            toggleButton.setBackgroundResource(R.drawable.bg_button_danger);
            portEdit.setEnabled(false);
            portEdit.setAlpha(0.55f);
            String active = String.valueOf(ProxyService.getActivePort());
            if (!portEdit.getText().toString().equals(active)) {
                portEdit.setText(active);
            }
        } else {
            statusDot.setBackgroundResource(R.drawable.dot_off);
            statusTitle.setText("Proxy detenido");
            statusPill.setText("DETENIDO");
            statusPill.setBackgroundResource(R.drawable.pill_off);
            statusPill.setTextColor(getColor(R.color.muted_dark));
            String err = ProxyService.getLastError();
            if (err != null) {
                statusDetail.setText(err);
                statusDetail.setTextColor(getColor(R.color.danger));
            } else {
                statusDetail.setText("Pulsa Activar proxy para empezar.");
                statusDetail.setTextColor(getColor(R.color.muted));
            }
            toggleButton.setText("Activar proxy");
            toggleButton.setBackgroundResource(R.drawable.bg_button_primary);
            portEdit.setEnabled(true);
            portEdit.setAlpha(1f);
        }

        List<String> addrs = running ? ProxyService.getActiveAddresses()
                : ProxyService.getLocalIpv4Addresses();
        configText.setText(buildConfig(addrs, previewPort));

        boolean unrestricted = isIgnoringBattery();
        batteryButton.setText(unrestricted ? "Batería sin restricciones" : "Quitar ahorro de batería");
        batteryButton.setAlpha(unrestricted ? 0.65f : 1f);
    }

    private static String buildConfig(List<String> addrs, int port) {
        if (addrs == null || addrs.isEmpty()) {
            return "Sin red local.\nActiva el hotspot o conéctate a una Wi-Fi.";
        }
        StringBuilder sb = new StringBuilder();
        boolean multi = addrs.size() > 1;
        for (int i = 0; i < addrs.size(); i++) {
            if (i > 0) {
                sb.append("\n\n");
            }
            String ip = addrs.get(i);
            String base = "http://" + ip + ":" + port;
            if (multi) {
                sb.append("# ").append(ip).append('\n');
            }
            sb.append("HTTP_PROXY=").append(base).append('\n');
            sb.append("HTTPS_PROXY=").append(base);
        }
        sb.append("\n\nNO_PROXY=localhost,127.0.0.1");
        return sb.toString();
    }
}
