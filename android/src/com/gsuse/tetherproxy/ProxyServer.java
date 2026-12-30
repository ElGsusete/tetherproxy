package com.gsuse.tetherproxy;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/** Proxy HTTP/HTTPS (CONNECT) en Java puro, sin dependencias de Android. */
public class ProxyServer {

    public interface Listener {
        void onLog(String message);

        /** Called when bytes actually flow (throttled) so the service only holds a wake lock while busy. */
        void onTraffic();
    }

    private static final int MAX_HEADER = 65536;
    private static final int BUFSIZE = 65536;
    private static final int MAX_CONCURRENT_CONNECTIONS = 64;
    private static final int DEFAULT_IDLE_TIMEOUT_MS = 10 * 60 * 1000;
    private static final long TRAFFIC_NOTIFY_INTERVAL_NS = 500_000_000L;

    private final String bindHost;
    private final int port;
    private final Listener listener;
    private final int idleTimeoutMs;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicLong sessionBytes = new AtomicLong(0L);
    private final AtomicInteger sessionConnections = new AtomicInteger(0);
    private volatile long startedAtMs = 0L;
    private final Semaphore connectionSlots = new Semaphore(MAX_CONCURRENT_CONNECTIONS);
    private final Set<Socket> activeClients =
            Collections.newSetFromMap(new ConcurrentHashMap<Socket, Boolean>());
    private final Object trafficLock = new Object();
    private long lastTrafficNotifyNs = 0L;
    private boolean trafficNotified = false;

    private ServerSocket serverSocket;
    private Thread acceptThread;
    private ExecutorService workers;

    public ProxyServer(String bindHost, int port, Listener listener) {
        this(bindHost, port, listener, DEFAULT_IDLE_TIMEOUT_MS);
    }

    public ProxyServer(String bindHost, int port, Listener listener, int idleTimeoutMs) {
        this.bindHost = bindHost;
        this.port = port;
        this.listener = listener;
        this.idleTimeoutMs = idleTimeoutMs > 0 ? idleTimeoutMs : DEFAULT_IDLE_TIMEOUT_MS;
    }

    public int getPort() {
        return port;
    }

    public boolean isRunning() {
        return running.get();
    }

    public long getSessionBytes() {
        return sessionBytes.get();
    }

    public int getSessionConnections() {
        return sessionConnections.get();
    }

    public long getStartedAtMs() {
        return startedAtMs;
    }

    public void start() throws IOException {
        if (!running.compareAndSet(false, true)) {
            return;
        }
        ServerSocket ss = new ServerSocket();
        try {
            ss.setReuseAddress(true);
            ss.bind(new InetSocketAddress(bindHost, port), 64);
        } catch (IOException e) {
            try {
                ss.close();
            } catch (IOException ignored) {
            }
            running.set(false);
            throw e;
        }
        sessionBytes.set(0L);
        sessionConnections.set(0);
        startedAtMs = System.currentTimeMillis();
        serverSocket = ss;
        workers = Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r, "proxy-worker");
            t.setDaemon(true);
            return t;
        });
        acceptThread = new Thread(() -> acceptLoop(ss), "proxy-accept");
        acceptThread.setDaemon(true);
        acceptThread.start();
        log("Proxy escuchando en " + bindHost + ":" + port);
    }

    public void stop() {
        if (!running.compareAndSet(true, false)) {
            return;
        }
        ServerSocket ss = serverSocket;
        serverSocket = null;
        if (ss != null) {
            try {
                ss.close();
            } catch (IOException ignored) {
            }
        }
        for (Socket s : new ArrayList<>(activeClients)) {
            closeQuietly(s);
        }
        activeClients.clear();
        ExecutorService w = workers;
        workers = null;
        if (w != null) {
            w.shutdownNow();
        }
        log("Proxy detenido");
    }

    private void acceptLoop(ServerSocket ss) {
        while (running.get()) {
            Socket client;
            try {
                client = ss.accept();
            } catch (SocketException e) {
                break;
            } catch (IOException e) {
                if (!running.get()) {
                    break;
                }
                log("accept: " + e.getMessage());
                continue;
            }
            if (!running.get()) {
                closeQuietly(client);
                break;
            }
            if (!connectionSlots.tryAcquire()) {
                rejectOverloaded(client);
                continue;
            }
            activeClients.add(client);
            ExecutorService w = workers;
            if (w == null) {
                activeClients.remove(client);
                connectionSlots.release();
                closeQuietly(client);
                break;
            }
            notifyTraffic();
            try {
                w.execute(() -> handleClient(client));
            } catch (RuntimeException rejected) {
                activeClients.remove(client);
                connectionSlots.release();
                closeQuietly(client);
            }
        }
    }

    private void handleClient(Socket client) {
        String peer = "?";
        try {
            if (client.getInetAddress() != null) {
                peer = client.getInetAddress().getHostAddress();
            }
            client.setSoTimeout(30000);
            InputStream in = client.getInputStream();
            OutputStream out = client.getOutputStream();

            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] tmp = new byte[8192];
            int headerEnd = -1;
            while (headerEnd < 0) {
                int n = in.read(tmp);
                if (n < 0) {
                    return;
                }
                buf.write(tmp, 0, n);
                if (buf.size() > MAX_HEADER) {
                    sendError(out, 431, "Request Header Fields Too Large");
                    return;
                }
                headerEnd = indexOfHeaderEnd(buf.toByteArray());
            }
            byte[] all = buf.toByteArray();
            byte[] headBytes = Arrays.copyOfRange(all, 0, headerEnd);
            byte[] rest = Arrays.copyOfRange(all, headerEnd + 4, all.length);

            String head = new String(headBytes, StandardCharsets.ISO_8859_1);
            String[] lines = head.split("\r\n", -1);
            String[] first = lines[0].trim().split(" +", 3);
            if (first.length != 3 || first[0].isEmpty() || first[1].isEmpty()) {
                sendError(out, 400, "Bad Request");
                return;
            }
            String method = first[0];
            String target = first[1];
            String version = first[2];

            List<String[]> headers = new ArrayList<>();
            for (int i = 1; i < lines.length; i++) {
                String line = lines[i];
                int colon = line.indexOf(':');
                if (colon <= 0) {
                    continue;
                }
                headers.add(new String[]{
                        line.substring(0, colon).trim(),
                        line.substring(colon + 1).trim()
                });
            }

            if (("GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method))
                    && isPacTarget(target)) {
                servePac(out, headerValue(headers, "Host"), "GET".equalsIgnoreCase(method));
            } else if ("CONNECT".equalsIgnoreCase(method)) {
                sessionConnections.incrementAndGet();
                handleConnect(client, out, peer, target, rest);
            } else {
                sessionConnections.incrementAndGet();
                handleHttp(client, out, peer, method, target, version, headers, rest);
            }
        } catch (IOException e) {
            // Cliente desconectado o error de red puntual.
        } catch (RuntimeException e) {
            log("Error con " + peer + ": " + e);
        } finally {
            activeClients.remove(client);
            closeQuietly(client);
            connectionSlots.release();
        }
    }

    private void handleConnect(Socket client, OutputStream out, String peer, String target, byte[] rest)
            throws IOException {
        String[] hp = splitHostPort(target, 443);
        if (hp == null) {
            sendError(out, 400, "Bad Request");
            return;
        }
        String host = hp[0];
        int port = parsePort(hp[1]);
        if (port < 0 || (port == this.port && isLocalHostName(host))) {
            sendError(out, 400, "Bad Request");
            return;
        }
        Socket upstream;
        try {
            upstream = connectTcp(host, port, 30000);
        } catch (IOException e) {
            log(peer + " CONNECT " + host + ":" + port + " FALLO (" + e.getMessage() + ")");
            sendError(out, 502, "Bad Gateway");
            return;
        }
        try {
            client.setSoTimeout(0);
            upstream.setSoTimeout(0);
            out.write("HTTP/1.1 200 Connection Established\r\n\r\n"
                    .getBytes(StandardCharsets.ISO_8859_1));
            out.flush();
            log(peer + " CONNECT " + host + ":" + port + " OK");
            if (rest.length > 0) {
                sessionBytes.addAndGet(rest.length);
                notifyTraffic();
                OutputStream uout = upstream.getOutputStream();
                uout.write(rest);
                uout.flush();
            }
            relay(client, upstream);
        } finally {
            closeQuietly(upstream);
        }
    }

    private void handleHttp(Socket client, OutputStream out, String peer, String method, String target,
                            String version, List<String[]> headers, byte[] rest) throws IOException {
        String url;
        if (target.startsWith("/")) {
            String hostHeader = null;
            for (String[] h : headers) {
                if ("Host".equalsIgnoreCase(h[0])) {
                    hostHeader = h[1];
                    break;
                }
            }
            if (hostHeader == null || hostHeader.isEmpty()) {
                sendError(out, 400, "Bad Request");
                return;
            }
            url = "http://" + hostHeader + target;
        } else {
            url = target;
        }

        ParsedUrl parsed = parseHttpUrl(url);
        if (parsed == null || (parsed.port == this.port && isLocalHostName(parsed.host))) {
            sendError(out, 400, "Bad Request");
            return;
        }

        boolean hasUpgrade = false;
        for (String[] h : headers) {
            if ("Upgrade".equalsIgnoreCase(h[0])) {
                hasUpgrade = true;
                break;
            }
        }

        List<String[]> outHeaders = new ArrayList<>();
        boolean haveHost = false;
        for (String[] h : headers) {
            String lk = h[0].toLowerCase(Locale.ROOT);
            if (lk.equals("proxy-connection") || lk.equals("proxy-authorization")
                    || lk.equals("proxy-authenticate")) {
                continue;
            }
            if (lk.equals("host")) {
                haveHost = true;
            }
            if (!hasUpgrade && (lk.equals("connection") || lk.equals("keep-alive"))) {
                continue;
            }
            outHeaders.add(h);
        }
        if (!haveHost) {
            outHeaders.add(0, new String[]{"Host", parsed.authority});
        }
        if (!hasUpgrade) {
            outHeaders.add(new String[]{"Connection", "close"});
        }

        Socket upstream;
        try {
            upstream = connectTcp(parsed.host, parsed.port, 30000);
        } catch (IOException e) {
            log(peer + " " + method + " " + url + " FALLO (" + e.getMessage() + ")");
            sendError(out, 502, "Bad Gateway");
            return;
        }
        try {
            client.setSoTimeout(0);
            upstream.setSoTimeout(0);
            StringBuilder sb = new StringBuilder();
            sb.append(method).append(' ').append(parsed.path).append(' ').append(version).append("\r\n");
            for (String[] h : outHeaders) {
                sb.append(h[0]).append(": ").append(h[1]).append("\r\n");
            }
            sb.append("\r\n");
            OutputStream uout = upstream.getOutputStream();
            uout.write(sb.toString().getBytes(StandardCharsets.ISO_8859_1));
            if (rest.length > 0) {
                sessionBytes.addAndGet(rest.length);
                notifyTraffic();
                uout.write(rest);
            }
            uout.flush();
            log(peer + " " + method + " " + url);
            relay(client, upstream);
        } finally {
            closeQuietly(upstream);
        }
    }

    private void relay(Socket client, Socket upstream) {
        Thread up = new Thread(() -> pipe(client, upstream), "proxy-pipe-c2s");
        up.setDaemon(true);
        up.start();
        pipe(upstream, client);
        try {
            client.shutdownOutput();
        } catch (IOException ignored) {
        }
    }

    private void pipe(Socket src, Socket dst) {
        try {
            src.setSoTimeout(idleTimeoutMs);
            InputStream in = src.getInputStream();
            OutputStream out = dst.getOutputStream();
            byte[] buf = new byte[BUFSIZE];
            int n;
            while ((n = in.read(buf)) != -1) {
                sessionBytes.addAndGet(n);
                notifyTraffic();
                out.write(buf, 0, n);
                out.flush();
            }
        } catch (IOException ignored) {
        } finally {
            try {
                dst.shutdownOutput();
            } catch (IOException ignored) {
            }
        }
    }

    private static boolean isPacTarget(String target) {
        return "/proxy.pac".equals(target) || target.startsWith("/proxy.pac?");
    }

    private static String headerValue(List<String[]> headers, String name) {
        for (String[] h : headers) {
            if (name.equalsIgnoreCase(h[0])) {
                return h[1];
            }
        }
        return null;
    }

    private static String pacProxyHost(String hostHeader) {
        if (hostHeader == null) {
            return "127.0.0.1";
        }
        String host = hostHeader.trim();
        if (host.startsWith("[")) {
            return "127.0.0.1";
        }
        int colon = host.lastIndexOf(':');
        if (colon > 0) {
            host = host.substring(0, colon);
        }
        if (host.isEmpty() || host.length() > 64) {
            return "127.0.0.1";
        }
        for (int i = 0; i < host.length(); i++) {
            char c = host.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9') || c == '.' || c == '-';
            if (!ok) {
                return "127.0.0.1";
            }
        }
        return host;
    }

    private static String buildPac(String proxyHost, int proxyPort) {
        StringBuilder sb = new StringBuilder();
        sb.append("function FindProxyForURL(url, host) {\n");
        sb.append("  if (isPlainHostName(host) || host == \"localhost\" || host == \"127.0.0.1\"");
        if (!"127.0.0.1".equals(proxyHost) && !"localhost".equals(proxyHost)) {
            sb.append(" || host == \"").append(proxyHost).append("\"");
        }
        sb.append(" || shExpMatch(host, \"127.*\") || shExpMatch(host, \"10.*\")")
                .append(" || shExpMatch(host, \"192.168.*\") || shExpMatch(host, \"169.254.*\")")
                .append(" || shExpMatch(host, \"*.local\")");
        for (int i = 16; i <= 31; i++) {
            sb.append(" || shExpMatch(host, \"172.").append(i).append(".*\")");
        }
        sb.append(") {\n    return \"DIRECT\";\n  }\n");
        sb.append("  return \"PROXY ").append(proxyHost).append(":").append(proxyPort).append("; DIRECT\";\n}\n");
        return sb.toString();
    }

    /** Sirve el PAC est?tico en el mismo puerto del proxy; no abre puertos ni hilos adicionales. */
    private void servePac(OutputStream out, String hostHeader, boolean includeBody) throws IOException {
        String proxyHost = pacProxyHost(hostHeader);
        byte[] body = buildPac(proxyHost, port).getBytes(StandardCharsets.UTF_8);
        String header = "HTTP/1.1 200 OK\r\n"
                + "Content-Type: application/x-ns-proxy-autoconfig; charset=utf-8\r\n"
                + "Cache-Control: no-store\r\n"
                + "Content-Length: " + body.length + "\r\n"
                + "Connection: close\r\n\r\n";
        out.write(header.getBytes(StandardCharsets.ISO_8859_1));
        if (includeBody) {
            out.write(body);
        }
        out.flush();
    }

    private static void rejectOverloaded(Socket client) {
        try {
            client.setSoTimeout(1000);
            OutputStream out = client.getOutputStream();
            sendError(out, 503, "Service Unavailable");
        } catch (IOException ignored) {
        } finally {
            closeQuietly(client);
        }
    }

    private static void sendError(OutputStream out, int code, String reason) {
        try {
            String body = code + " " + reason + "\n";
            String resp = "HTTP/1.1 " + code + " " + reason + "\r\n"
                    + "Content-Type: text/plain\r\n"
                    + "Content-Length: " + body.length() + "\r\n"
                    + "Connection: close\r\n\r\n" + body;
            out.write(resp.getBytes(StandardCharsets.ISO_8859_1));
            out.flush();
        } catch (IOException ignored) {
        }
    }

    private static int indexOfHeaderEnd(byte[] data) {
        for (int i = 0; i + 3 < data.length; i++) {
            if (data[i] == 13 && data[i + 1] == 10 && data[i + 2] == 13 && data[i + 3] == 10) {
                return i;
            }
        }
        return -1;
    }

    /** Devuelve {host, puerto} o null si la sintaxis no es valida. */
    private static String[] splitHostPort(String target, int defaultPort) {
        if (target == null || target.isEmpty()) {
            return null;
        }
        String host;
        String portStr = null;
        if (target.startsWith("[")) {
            int end = target.indexOf(']');
            if (end < 0) {
                return null;
            }
            host = target.substring(1, end);
            String rest = target.substring(end + 1);
            if (!rest.isEmpty()) {
                if (!rest.startsWith(":")) {
                    return null;
                }
                portStr = rest.substring(1);
            }
        } else {
            int colon = target.lastIndexOf(':');
            if (colon >= 0) {
                host = target.substring(0, colon);
                portStr = target.substring(colon + 1);
            } else {
                host = target;
            }
        }
        if (host.isEmpty()) {
            return null;
        }
        if (host.indexOf(':') >= 0 && !target.startsWith("[")) {
            return null;
        }
        int port = defaultPort;
        if (portStr != null) {
            port = parsePort(portStr);
            if (port < 0) {
                return null;
            }
        }
        return new String[]{host, String.valueOf(port)};
    }

    /** Prueba todas las direcciones resueltas (IPv4/IPv6) hasta que una conecte. */
    private static Socket connectTcp(String host, int port, int timeoutMs) throws IOException {
        java.net.InetAddress[] addrs = java.net.InetAddress.getAllByName(host);
        IOException last = null;
        for (java.net.InetAddress addr : addrs) {
            Socket s = new Socket();
            try {
                s.connect(new InetSocketAddress(addr, port), timeoutMs);
                return s;
            } catch (IOException e) {
                last = e;
                closeQuietly(s);
            }
        }
        if (last != null) {
            throw last;
        }
        throw new IOException("Sin direcciones para " + host);
    }

    private static boolean isLocalHostName(String host) {
        if (host == null) {
            return false;
        }
        String h = host.toLowerCase(Locale.ROOT);
        return h.equals("localhost") || h.equals("::1") || h.equals("0.0.0.0")
                || h.startsWith("127.") || h.equals("[::1]");
    }

    private static int parsePort(String s) {
        if (s == null || s.isEmpty() || s.length() > 5) {
            return -1;
        }
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') {
                return -1;
            }
        }
        int v = Integer.parseInt(s);
        return (v >= 1 && v <= 65535) ? v : -1;
    }

    private static final class ParsedUrl {
        final String authority;
        final String host;
        final int port;
        final String path;

        ParsedUrl(String authority, String host, int port, String path) {
            this.authority = authority;
            this.host = host;
            this.port = port;
            this.path = path;
        }
    }

    private static ParsedUrl parseHttpUrl(String url) {
        int schemeEnd = url.indexOf("://");
        if (schemeEnd <= 0) {
            return null;
        }
        String scheme = url.substring(0, schemeEnd);
        if (!"http".equalsIgnoreCase(scheme)) {
            return null;
        }
        int authStart = schemeEnd + 3;
        int pathStart = -1;
        for (int i = authStart; i < url.length(); i++) {
            char c = url.charAt(i);
            if (c == '/' || c == '?' || c == '#') {
                pathStart = i;
                break;
            }
        }
        String authority = pathStart < 0 ? url.substring(authStart) : url.substring(authStart, pathStart);
        String path = pathStart < 0 ? "/" : url.substring(pathStart);
        int hash = path.indexOf('#');
        if (hash >= 0) {
            path = path.substring(0, hash);
        }
        if (path.isEmpty()) {
            path = "/";
        } else if (path.charAt(0) == '?') {
            path = "/" + path;
        }
        int at = authority.lastIndexOf('@');
        if (at >= 0) {
            authority = authority.substring(at + 1);
        }
        if (authority.isEmpty()) {
            return null;
        }

        String host;
        int port = 80;
        if (authority.startsWith("[")) {
            int end = authority.indexOf(']');
            if (end < 0) {
                return null;
            }
            host = authority.substring(1, end);
            if (end + 1 < authority.length()) {
                if (authority.charAt(end + 1) != ':') {
                    return null;
                }
                port = parsePort(authority.substring(end + 2));
                if (port < 0) {
                    return null;
                }
            }
        } else {
            int firstColon = authority.indexOf(':');
            int lastColon = authority.lastIndexOf(':');
            if (firstColon >= 0) {
                if (firstColon != lastColon) {
                    return null;
                }
                host = authority.substring(0, firstColon);
                String ps = authority.substring(firstColon + 1);
                if (!ps.isEmpty()) {
                    port = parsePort(ps);
                    if (port < 0) {
                        return null;
                    }
                }
            } else {
                host = authority;
            }
        }
        if (host.isEmpty()) {
            return null;
        }
        return new ParsedUrl(authority, host, port, path);
    }

    private void log(String message) {
        Listener l = listener;
        if (l != null) {
            try {
                l.onLog(message);
            } catch (RuntimeException ignored) {
            }
        }
    }

    private void notifyTraffic() {
        boolean notify;
        synchronized (trafficLock) {
            long now = System.nanoTime();
            if (!trafficNotified || now - lastTrafficNotifyNs >= TRAFFIC_NOTIFY_INTERVAL_NS) {
                trafficNotified = true;
                lastTrafficNotifyNs = now;
                notify = true;
            } else {
                notify = false;
            }
        }
        if (!notify) {
            return;
        }
        Listener l = listener;
        if (l != null) {
            try {
                l.onTraffic();
            } catch (RuntimeException ignored) {
            }
        }
    }

    private static void closeQuietly(Socket s) {
        if (s != null) {
            try {
                s.close();
            } catch (IOException ignored) {
            }
        }
    }
}
