package ministock.rmi;

import ministock.model.Product;
import ministock.model.SellResult;
import ministock.store.InventoryStore;
import ministock.store.StoreException;

import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.util.List;
import java.util.Optional;

/**
 * Buổi 9: bộ chuyển đổi (adapter) biến lời gọi InventoryStore thành lời gọi RMI.
 * Nhờ đó gateway dùng lại nguyên Protocol và PooledTcpServer, chỉ đổi nguồn dữ liệu.
 * Nếu RMI server chết, thử tra cứu lại một lần (server có thể vừa khởi động lại); vẫn lỗi thì ném StoreException.
 */
public class RmiStore implements InventoryStore {
    private final String host;
    private final int port;
    private volatile StockRemote remote;

    public RmiStore(String host, int port) {
        this.host = host;
        this.port = port;
    }

    private interface Call<T> { T run(StockRemote r) throws RemoteException; }

    // >>> call
    private <T> T call(Call<T> c) {
        Exception last = null;
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                if (remote == null) remote = (StockRemote) LocateRegistry.getRegistry(host, port).lookup(RmiServer.NAME);
                return c.run(remote);
            } catch (Exception e) {            // RemoteException, NotBoundException: quên stub cũ rồi tra cứu lại
                last = e;
                remote = null;
            }
        }
        throw new StoreException("SERVICE_UNAVAILABLE", last);
    }
    // <<<

    @Override public Optional<Product> get(String code) { return Optional.ofNullable(call(r -> r.get(code))); }
    @Override public List<Product> list() { return call(StockRemote::list); }
    @Override public boolean add(Product p) { return call(r -> r.add(p)); }
    @Override public SellResult sell(String code, int qty) { return call(r -> r.sell(code, qty)); }
    @Override public boolean restock(String code, int qty) { return call(r -> r.restock(code, qty)); }
}
