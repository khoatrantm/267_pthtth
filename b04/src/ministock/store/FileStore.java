package ministock.store;

import ministock.model.Product;
import ministock.model.SellResult;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Optional;

/**
 * Kho lưu xuống tệp văn bản UTF-8 (mỗi dòng: code|name|price|qty). Buổi 2: Stream và tệp.
 * Ghi vào tệp tạm rồi đổi tên để không bao giờ để lại tệp ghi dở.
 */
public class FileStore implements InventoryStore {
    private final Path file;
    private final MemoryStore mem = new MemoryStore();

    public FileStore(Path file) {
        this.file = file;
        load();
    }

    // >>> load
    private void load() {
        if (!Files.exists(file)) return;
        try (BufferedReader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) continue;
                mem.add(Product.fromLine(line));
            }
        } catch (IOException e) {
            throw new StoreException("Không đọc được " + file, e);
        }
    }
    // <<<

    // >>> save
    private void save() {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try (BufferedWriter out = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            out.write("# code|name|price|qty");
            out.newLine();
            for (Product p : mem.list()) {
                out.write(p.toLine());
                out.newLine();
            }
        } catch (IOException e) {
            throw new StoreException("Không ghi được " + tmp, e);
        }
        try {
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new StoreException("Không thay được " + file, e);
        }
    }
    // <<<

    @Override public synchronized Optional<Product> get(String code) { return mem.get(code); }
    @Override public synchronized List<Product> list() { return mem.list(); }

    @Override
    public synchronized boolean add(Product p) {
        boolean ok = mem.add(p);
        if (ok) save();
        return ok;
    }

    @Override
    public synchronized SellResult sell(String code, int qty) {
        SellResult r = mem.sell(code, qty);
        if (r.isOk()) save();
        return r;
    }

    @Override
    public synchronized boolean restock(String code, int qty) {
        boolean ok = mem.restock(code, qty);
        if (ok) save();
        return ok;
    }
}
