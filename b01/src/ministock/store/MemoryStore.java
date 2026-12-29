package ministock.store;

import ministock.model.Product;
import ministock.model.SellResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * PHIÊN BẢN BUỔI 1: kho trong bộ nhớ, CHƯA an toàn đa luồng.
 * Ở Buổi 2 sinh viên sẽ chứng minh lỗi "mất cập nhật" rồi sửa bằng synchronized.
 */
public class MemoryStore implements InventoryStore {
    private final Map<String, Product> map = new HashMap<>();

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
    public Optional<Product> get(String code) {
        return Optional.ofNullable(map.get(code));
    }

    @Override
    public List<Product> list() {
        List<Product> all = new ArrayList<>(map.values());
        all.sort(Comparator.comparing(Product::code));
        return all;
    }

    @Override
    public boolean add(Product p) {
        return map.putIfAbsent(p.code(), p) == null;
    }

    // >>> sell
    @Override
    public SellResult sell(String code, int qty) {
        if (qty <= 0) throw new IllegalArgumentException("INVALID_QTY");
        Product p = map.get(code);                       // (1) đọc
        if (p == null) return SellResult.notFound();
        if (p.qty() < qty) return SellResult.insufficient(p.qty());
        map.put(code, p.withQty(p.qty() - qty));         // (2) ghi: luồng khác có thể xen vào giữa (1) và (2)
        return SellResult.ok(p.qty() - qty);
    }
    // <<<

    @Override
    public boolean restock(String code, int qty) {
        if (qty <= 0) throw new IllegalArgumentException("INVALID_QTY");
        Product p = map.get(code);
        if (p == null) return false;
        map.put(code, p.withQty(p.qty() + qty));
        return true;
    }
}
