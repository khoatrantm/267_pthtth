package ministock.rmi;

import ministock.model.Product;
import ministock.model.SellResult;
import ministock.store.InventoryStore;

import java.util.ArrayList;
import java.util.List;

/** Cài đặt phía server của StockRemote: chỉ ủy quyền cho InventoryStore (bộ nhớ, tệp hoặc JDBC). */
public class StockRemoteImpl implements StockRemote {
    private final InventoryStore store;

    public StockRemoteImpl(InventoryStore store) { this.store = store; }

    @Override public Product get(String code) { return store.get(code).orElse(null); }
    @Override public List<Product> list() { return new ArrayList<>(store.list()); }
    @Override public boolean add(Product p) { return store.add(p); }
    @Override public SellResult sell(String code, int qty) { return store.sell(code, qty); }
    @Override public boolean restock(String code, int qty) { return store.restock(code, qty); }
}
