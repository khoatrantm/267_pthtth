package ministock.rmi;

import ministock.store.FileStore;
import ministock.store.InventoryStore;
import ministock.store.MemoryStore;

import java.nio.file.Path;
import java.rmi.NoSuchObjectException;
import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

/**
 * Buổi 6: RMI server. Từ Java 5 không cần rmic để sinh stub, từ Java 17 không dùng SecurityManager.
 * Cố định cả cổng registry (1099) và cổng đối tượng (1100) để dễ mở firewall và dễ publish cổng trong Docker.
 */
public class RmiServer implements AutoCloseable {
    public static final String NAME = "StockService";

    private final StockRemoteImpl impl;
    private final int registryPort;
    private final int objectPort;
    private Registry registry;

    public RmiServer(InventoryStore store, int registryPort, int objectPort) {
        this.impl = new StockRemoteImpl(store);
        this.registryPort = registryPort;
        this.objectPort = objectPort;
    }

    // >>> start
    public void start() throws RemoteException {
        registry = LocateRegistry.createRegistry(registryPort);                 // registry chạy trong cùng JVM
        StockRemote stub = (StockRemote) UnicastRemoteObject.exportObject(impl, objectPort);
        registry.rebind(NAME, stub);                                            // đăng ký tên cho client tra cứu
    }
    // <<<

    public int registryPort() { return registryPort; }

    @Override
    public void close() {
        try { registry.unbind(NAME); } catch (RemoteException | NotBoundException ignored) { }
        try { UnicastRemoteObject.unexportObject(impl, true); } catch (NoSuchObjectException ignored) { }
        try { UnicastRemoteObject.unexportObject(registry, true); } catch (NoSuchObjectException ignored) { }
    }

    /**
     * java ministock.rmi.RmiServer [cổng registry] [cổng đối tượng] [tệp dữ liệu]
     * Khi chạy qua mạng/Docker, đặt thêm -Djava.rmi.server.hostname=<địa chỉ client dùng để tới server>.
     */
    public static void main(String[] args) throws Exception {
        int reg = args.length > 0 ? Integer.parseInt(args[0]) : 1099;
        int obj = args.length > 1 ? Integer.parseInt(args[1]) : 1100;
        InventoryStore store = args.length > 2 ? new FileStore(Path.of(args[2])) : MemoryStore.withSampleData();
        RmiServer server = new RmiServer(store, reg, obj);
        server.start();
        System.out.println("RMI server '" + NAME + "' sẵn sàng: registry " + reg + ", đối tượng " + obj);
        Thread.currentThread().join();
    }
}
