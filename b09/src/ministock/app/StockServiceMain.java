package ministock.app;

import ministock.rmi.RmiServer;
import ministock.store.JdbcStore;

/**
 * Buổi 7-9: dịch vụ kho = RMI server + JDBC. Cấu hình bằng biến môi trường (phù hợp Docker):
 *   DB_URL, DB_USER, DB_PASS   - kết nối CSDL (mặc định SQLite tệp ministock.db)
 *   RMI_PORT (1099), RMI_OBJ_PORT (1100)
 *   RMI_HOSTNAME               - địa chỉ mà client dùng để tới server (bắt buộc khi chạy trong container)
 */
public class StockServiceMain {
    // >>> main
    public static void main(String[] args) throws Exception {
        String host = System.getenv("RMI_HOSTNAME");
        if (host != null && !host.isBlank()) System.setProperty("java.rmi.server.hostname", host);

        int reg = Integer.parseInt(System.getenv().getOrDefault("RMI_PORT", "1099"));
        int obj = Integer.parseInt(System.getenv().getOrDefault("RMI_OBJ_PORT", "1100"));

        JdbcStore store = waitForDatabase();
        RmiServer server = new RmiServer(store, reg, obj);
        server.start();
        System.out.println("StockService sẵn sàng (registry " + reg + ", đối tượng " + obj + ")");
        Thread.currentThread().join();
    }
    // <<<

    /** Container CSDL có thể khởi động chậm hơn: thử lại vài lần trước khi bỏ cuộc. */
    private static JdbcStore waitForDatabase() throws InterruptedException {
        RuntimeException last = null;
        for (int i = 1; i <= 15; i++) {
            try {
                return JdbcStore.fromEnv();
            } catch (RuntimeException e) {
                last = e;
                System.out.println("Chờ CSDL (" + i + "/15): " + e.getMessage());
                Thread.sleep(2000);
            }
        }
        throw last;
    }
}
