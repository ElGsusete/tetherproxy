import com.gsuse.tetherproxy.ProxyServer;

public class ProxyServerTest {
    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 18080;
        int seconds = args.length > 1 ? Integer.parseInt(args[1]) : 60;
        ProxyServer server = new ProxyServer("127.0.0.1", port, new ProxyServer.Listener() {
            @Override
            public void onLog(String message) {
                System.out.println("[proxy] " + message);
            }

            @Override
            public void onActiveConnectionsChanged(int count) {
                System.out.println("[active] " + count);
            }
        });
        server.start();
        System.out.println("READY " + port);
        System.out.flush();
        Thread.sleep(seconds * 1000L);
        server.stop();
        System.out.println("STOPPED");
        System.out.flush();
    }
}
