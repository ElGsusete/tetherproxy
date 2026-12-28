import com.gsuse.tetherproxy.ProxyServer;

public class ProxyServerTest {
    private static long lastTrafficLog = 0L;

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 18080;
        int seconds = args.length > 1 ? Integer.parseInt(args[1]) : 60;
        int idleTimeoutMs = args.length > 2 ? Integer.parseInt(args[2]) : 0;
        ProxyServer.Listener listener = new ProxyServer.Listener() {
            @Override
            public void onLog(String message) {
                System.out.println("[proxy] " + message);
            }

            @Override
            public void onTraffic() {
                long now = System.currentTimeMillis();
                if (now - lastTrafficLog > 1000L) {
                    lastTrafficLog = now;
                    System.out.println("[traffic]");
                }
            }
        };
        ProxyServer server = idleTimeoutMs > 0
                ? new ProxyServer("127.0.0.1", port, listener, idleTimeoutMs)
                : new ProxyServer("127.0.0.1", port, listener);
        server.start();
        System.out.println("READY " + port);
        System.out.flush();
        Thread.sleep(seconds * 1000L);
        server.stop();
        System.out.println("STOPPED");
        System.out.flush();
    }
}
