package ministock.store;

import ministock.model.Product;
import ministock.model.SellResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/** Kho trong bộ nhớ, an toàn khi nhiều luồng cùng truy cập (Buổi 2). */
public class MemoryStore implements InventoryStore {
    private final Map<String, Product> map = new TreeMap<>();

    public static MemoryStore withSampleData() {
        MemoryStore s = new MemoryStore();
        s.add(new Product("SP01", "Bút bi Thiên Long", 5000, 100));
        s.add(new Product("SP02", "Tập 96 trang", 12000, 50));
        s.add(new Product("SP03", "Thước kẻ 20cm", 4000, 80));
        s.add(new Product("SP04", "Máy tính Casio FX-580", 600000, 10));
        s.add(new Product("SP05", "Balo sinh viên", 250000, 15));
        return s;
    }

    @Override
    public synchronized Optional<Product> get(String code) {
        return Optional.ofNullable(map.get(code));
    }

    @Override
    public synchronized List<Product> list() {
        return new ArrayList<>(map.values());
    }

    @Override
    public synchronized boolean add(Product p) {
        return map.putIfAbsent(p.code(), p) == null;
    }

    // >>> sell
    @Override
    public synchronized SellResult sell(String code, int qty) {
        if (qty <= 0) throw new IllegalArgumentException("INVALID_QTY");
        Product p = map.get(code);
        if (p == null) return SellResult.notFound();
        if (p.qty() < qty) return SellResult.insufficient(p.qty());
        map.put(code, p.withQty(p.qty() - qty));
        return SellResult.ok(p.qty() - qty);
    }
    // <<<

    @Override
    public synchronized boolean restock(String code, int qty) {
        if (qty <= 0) throw new IllegalArgumentException("INVALID_QTY");
        Product p = map.get(code);
        if (p == null) return false;
        map.put(code, p.withQty(p.qty() + qty));
        return true;
    }
}
