package ministock.demo;

import ministock.model.Product;
import ministock.store.InventoryStore;
import ministock.store.MemoryStore;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Buổi 2: chứng minh điều kiện tranh chấp (race condition).
 * N luồng cùng bán 1 đơn vị, M lần mỗi luồng. Kỳ vọng: tồn cuối = tồn đầu - số lần bán thành công.
 * Với MemoryStore chưa đồng bộ (phiên bản Buổi 1) kết quả sai; sau khi thêm synchronized thì đúng.
 */
public class RaceDemo {
    public static void main(String[] args) throws Exception {
        int threads = args.length > 0 ? Integer.parseInt(args[0]) : 8;
        int each = args.length > 1 ? Integer.parseInt(args[1]) : 20_000;

        InventoryStore store = new MemoryStore();
        int initial = threads * each + 5;                              // đủ hàng để không bao giờ hết
        store.add(new Product("RACE", "Hàng thử nghiệm", 1000, initial));

        AtomicInteger sold = new AtomicInteger();
        List<Thread> list = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            Thread t = new Thread(() -> {
                for (int k = 0; k < each; k++) if (store.sell("RACE", 1).isOk()) sold.incrementAndGet();
            });
            list.add(t);
            t.start();
        }
        for (Thread t : list) t.join();

        int remaining = store.get("RACE").orElseThrow().qty();
        int expected = initial - sold.get();
        System.out.println("Đã bán (đếm bằng AtomicInteger): " + sold.get());
        System.out.println("Tồn kho kỳ vọng: " + expected + " | Tồn kho thực tế: " + remaining);
        System.out.println(remaining == expected ? "ĐÚNG" : "SAI: mất " + (remaining - expected) + " lượt cập nhật (race condition)");
    }
}
