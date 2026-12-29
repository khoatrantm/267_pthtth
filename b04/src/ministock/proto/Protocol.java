package ministock.proto;

import ministock.model.Product;
import ministock.model.SellResult;
import ministock.store.InventoryStore;
import ministock.store.StoreException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Giao thức dòng của MiniStock. Lớp này chỉ xử lý LOGIC (chuỗi vào, danh sách dòng ra),
 * không biết gì về socket, nên có thể kiểm thử độc lập và dùng chung cho TCP, UDP, gateway.
 *
 * Lệnh: PING | GET code | LIST | ADD code|name|price|qty | SELL code qty | RESTOCK code qty | STATS | QUIT
 * Phản hồi: dòng đầu bắt đầu bằng "OK" hoặc "ERR <MÃ_LỖI>". LIST trả "OK n" rồi n dòng dữ liệu.
 */
public class Protocol {
    public static final int MAX_LINE = 1024;

    /** Kết quả xử lý một yêu cầu: các dòng cần gửi và có đóng kết nối sau đó hay không. */
    public record Response(List<String> lines, boolean close) {
        static Response one(String line) { return new Response(List.of(line), false); }
    }

    private final InventoryStore store;
    private final Stats stats;

    public Protocol(InventoryStore store) { this(store, new Stats()); }

    public Protocol(InventoryStore store, Stats stats) {
        this.store = store;
        this.stats = stats;
    }

    // >>> handle
    public Response handle(String line) {
        stats.countRequest();
        String req = line == null ? "" : line.strip();
        if (req.isEmpty()) return Response.one("ERR EMPTY_REQUEST");

        String[] p = req.split("\\s+", 2);
        String cmd = p[0].toUpperCase(Locale.ROOT);
        String arg = p.length > 1 ? p[1].strip() : "";

        try {
            switch (cmd) {
                case "PING":    return Response.one("OK PONG");
                case "GET":     return get(arg);
                case "LIST":    return list();
                case "ADD":     return add(arg);
                case "SELL":    return sellOrRestock(arg, true);
                case "RESTOCK": return sellOrRestock(arg, false);
                case "STATS":   return Response.one("OK clients=" + stats.active() + " requests=" + stats.requests());
                case "QUIT":    return new Response(List.of("OK BYE"), true);
                default:        return Response.one("ERR UNKNOWN_COMMAND");
            }
        } catch (StoreException e) {
            return Response.one("ERR SERVICE_UNAVAILABLE");
        }
    }
    // <<<

    private Response get(String code) {
        if (code.isEmpty()) return Response.one("ERR INVALID_FORMAT");
        Optional<Product> p = store.get(code);
        return p.isPresent() ? Response.one("OK " + p.get().toLine()) : Response.one("ERR NOT_FOUND");
    }

    private Response list() {
        List<Product> all = store.list();
        List<String> out = new ArrayList<>();
        out.add("OK " + all.size());
        for (Product p : all) out.add(p.toLine());
        return new Response(out, false);
    }

    // >>> add
    private Response add(String arg) {
        try {
            Product p = Product.fromLine(arg);
            return store.add(p) ? Response.one("OK ADDED") : Response.one("ERR DUPLICATE");
        } catch (IllegalArgumentException e) {
            return Response.one("ERR " + e.getMessage());
        }
    }
    // <<<

    // >>> sell
    private Response sellOrRestock(String arg, boolean sell) {
        String[] a = arg.split("\\s+");
        if (a.length != 2 || a[0].isEmpty()) return Response.one("ERR INVALID_FORMAT");
        int qty;
        try {
            qty = Integer.parseInt(a[1]);
        } catch (NumberFormatException e) {
            return Response.one("ERR INVALID_NUMBER");
        }
        if (qty <= 0) return Response.one("ERR INVALID_QTY");

        if (sell) {
            SellResult r = store.sell(a[0], qty);
            return switch (r.status()) {
                case OK -> Response.one("OK " + r.remaining());
                case NOT_FOUND -> Response.one("ERR NOT_FOUND");
                case INSUFFICIENT_STOCK -> Response.one("ERR INSUFFICIENT_STOCK");
            };
        }
        if (!store.restock(a[0], qty)) return Response.one("ERR NOT_FOUND");
        return Response.one("OK " + store.get(a[0]).map(Product::qty).orElse(0));
    }
    // <<<
}
