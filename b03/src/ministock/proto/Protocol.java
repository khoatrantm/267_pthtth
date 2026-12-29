package ministock.proto;

import ministock.model.Product;
import ministock.store.InventoryStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * PHIÊN BẢN BUỔI 3: chỉ có PING, GET, LIST, QUIT.
 * Buổi 4 mở rộng thêm ADD, SELL, RESTOCK, STATS.
 */
public class Protocol {
    public record Response(List<String> lines, boolean close) {
        static Response one(String line) { return new Response(List.of(line), false); }
    }

    private final InventoryStore store;

    public Protocol(InventoryStore store) {
        this.store = store;
    }

    // >>> handle
    public Response handle(String line) {
        String req = line == null ? "" : line.strip();
        if (req.isEmpty()) return Response.one("ERR EMPTY_REQUEST");

        String[] p = req.split("\\s+", 2);
        String cmd = p[0].toUpperCase(Locale.ROOT);
        String arg = p.length > 1 ? p[1].strip() : "";

        switch (cmd) {
            case "PING": return Response.one("OK PONG");
            case "GET": {
                if (arg.isEmpty()) return Response.one("ERR INVALID_FORMAT");
                Optional<Product> prod = store.get(arg);
                return prod.isPresent() ? Response.one("OK " + prod.get().toLine())
                                        : Response.one("ERR NOT_FOUND");
            }
            case "LIST": {
                List<Product> all = store.list();
                List<String> out = new ArrayList<>();
                out.add("OK " + all.size());
                for (Product x : all) out.add(x.toLine());
                return new Response(out, false);
            }
            case "QUIT": return new Response(List.of("OK BYE"), true);
            default: return Response.one("ERR UNKNOWN_COMMAND");
        }
    }
    // <<<
}
