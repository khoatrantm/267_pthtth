package ministock.app;

import ministock.net.PooledTcpServer;
import ministock.proto.Protocol;
import ministock.proto.Stats;
import ministock.rmi.RmiStore;

/**
 * Buổi 9: cổng vào (gateway). Client nói giao thức dòng qua TCP; gateway chuyển thành lời gọi RMI tới StockService.
 *   TCP_PORT (5000), MAX_CLIENTS (50), TIMEOUT_MS (30000), RMI_HOST (localhost), RMI_PORT (1099)
 */
public class Gateway {
    // >>> main
    public static void main(String[] args) throws Exception {
        int tcp = Integer.parseInt(System.getenv().getOrDefault("TCP_PORT", "5000"));
        int max = Integer.parseInt(System.getenv().getOrDefault("MAX_CLIENTS", "50"));
        int timeout = Integer.parseInt(System.getenv().getOrDefault("TIMEOUT_MS", "30000"));
        String rmiHost = System.getenv().getOrDefault("RMI_HOST", "localhost");
        int rmiPort = Integer.parseInt(System.getenv().getOrDefault("RMI_PORT", "1099"));

        Stats stats = new Stats();
        Protocol protocol = new Protocol(new RmiStore(rmiHost, rmiPort), stats);
        new PooledTcpServer(tcp, protocol, stats, max, timeout).start();
        System.out.println("Gateway -> RMI " + rmiHost + ":" + rmiPort);
        Thread.currentThread().join();
    }
    // <<<
}
