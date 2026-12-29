package ministock.store;

import ministock.model.Product;
import ministock.model.SellResult;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Buổi 7: kho lưu trong cơ sở dữ liệu qua JDBC. SQL viết theo chuẩn chung nên chạy được trên
 * SQLite (Buổi 7) và PostgreSQL (Buổi 8, 9) chỉ bằng cách đổi DB_URL.
 *
 * Mỗi thao tác mở một Connection riêng (đơn giản, an toàn đa luồng; thực tế dùng connection pool).
 * Tính đúng đắn khi nhiều người bán cùng lúc do CSDL bảo đảm bằng UPDATE có điều kiện, không phải do synchronized.
 */
public class JdbcStore implements InventoryStore {
    private final String url, user, pass;

    public JdbcStore(String url, String user, String pass) {
        this.url = url;
        this.user = user;
        this.pass = pass;
        initSchema();
    }

    /** Đọc cấu hình từ biến môi trường DB_URL, DB_USER, DB_PASS (mặc định: SQLite tệp ministock.db). */
    public static JdbcStore fromEnv() {
        String url = System.getenv().getOrDefault("DB_URL", "jdbc:sqlite:ministock.db");
        return new JdbcStore(url, System.getenv("DB_USER"), System.getenv("DB_PASS"));
    }

    // >>> open
    private Connection open() throws SQLException {
        return DriverManager.getConnection(url, user, pass);
    }
    // <<<

    // >>> schema
    private void initSchema() {
        try (Connection c = open(); Statement st = c.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS product ("
                    + "code VARCHAR(20) PRIMARY KEY, name VARCHAR(100) NOT NULL, "
                    + "price BIGINT NOT NULL CHECK (price >= 0), qty INTEGER NOT NULL CHECK (qty >= 0))");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS stock_log ("
                    + "id VARCHAR(36) PRIMARY KEY, code VARCHAR(20) NOT NULL, delta INTEGER NOT NULL, ts BIGINT NOT NULL)");
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM product")) {
                rs.next();
                if (rs.getInt(1) == 0) {
                    for (Product p : MemoryStore.withSampleData().list()) insert(c, p);
                }
            }
        } catch (SQLException e) {
            throw new StoreException("Không khởi tạo được CSDL " + url, e);
        }
    }
    // <<<

    private static void insert(Connection c, Product p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO product(code, name, price, qty) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, p.code());
            ps.setString(2, p.name());
            ps.setLong(3, p.price());
            ps.setInt(4, p.qty());
            ps.executeUpdate();
        }
    }

    private static Product read(ResultSet rs) throws SQLException {
        return new Product(rs.getString("code"), rs.getString("name"), rs.getLong("price"), rs.getInt("qty"));
    }

    // >>> get
    @Override
    public Optional<Product> get(String code) {
        try (Connection c = open();
             PreparedStatement ps = c.prepareStatement("SELECT code, name, price, qty FROM product WHERE code = ?")) {
            ps.setString(1, code);                                  // tham số hóa: chống SQL injection
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(read(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new StoreException("get thất bại", e);
        }
    }
    // <<<

    @Override
    public List<Product> list() {
        try (Connection c = open();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT code, name, price, qty FROM product ORDER BY code")) {
            List<Product> out = new ArrayList<>();
            while (rs.next()) out.add(read(rs));
            return out;
        } catch (SQLException e) {
            throw new StoreException("list thất bại", e);
        }
    }

    @Override
    public boolean add(Product p) {
        try (Connection c = open()) {
            insert(c, p);
            return true;
        } catch (SQLException e) {
            if (get(p.code()).isPresent()) return false;            // trùng khóa chính
            throw new StoreException("add thất bại", e);
        }
    }

    // >>> sell
    @Override
    public SellResult sell(String code, int qty) {
        if (qty <= 0) throw new IllegalArgumentException("INVALID_QTY");
        try (Connection c = open()) {
            c.setAutoCommit(false);                                  // bắt đầu giao dịch
            try {
                int updated;
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE product SET qty = qty - ? WHERE code = ? AND qty >= ?")) {
                    ps.setInt(1, qty);
                    ps.setString(2, code);
                    ps.setInt(3, qty);
                    updated = ps.executeUpdate();                    // kiểm tra tồn và trừ tồn trong MỘT câu lệnh
                }
                if (updated == 0) {
                    c.rollback();
                    return get(code).isPresent() ? SellResult.insufficient(get(code).get().qty()) : SellResult.notFound();
                }
                log(c, code, -qty);                                  // thao tác 2 trong cùng giao dịch
                int remaining = remaining(c, code);
                c.commit();                                          // cả hai thao tác cùng có hiệu lực
                return SellResult.ok(remaining);
            } catch (SQLException e) {
                c.rollback();                                        // một thao tác lỗi thì hủy tất cả
                throw e;
            }
        } catch (SQLException e) {
            throw new StoreException("sell thất bại", e);
        }
    }
    // <<<

    @Override
    public boolean restock(String code, int qty) {
        if (qty <= 0) throw new IllegalArgumentException("INVALID_QTY");
        try (Connection c = open()) {
            c.setAutoCommit(false);
            try {
                int updated;
                try (PreparedStatement ps = c.prepareStatement("UPDATE product SET qty = qty + ? WHERE code = ?")) {
                    ps.setInt(1, qty);
                    ps.setString(2, code);
                    updated = ps.executeUpdate();
                }
                if (updated == 0) {
                    c.rollback();
                    return false;
                }
                log(c, code, qty);
                c.commit();
                return true;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new StoreException("restock thất bại", e);
        }
    }

    private static void log(Connection c, String code, int delta) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO stock_log(id, code, delta, ts) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, UUID.randomUUID().toString());
            ps.setString(2, code);
            ps.setInt(3, delta);
            ps.setLong(4, System.currentTimeMillis());
            ps.executeUpdate();
        }
    }

    private static int remaining(Connection c, String code) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT qty FROM product WHERE code = ?")) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Dùng cho kiểm thử/giảng dạy: số dòng nhật ký của một mã hàng. */
    public int logCount(String code) {
        try (Connection c = open();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM stock_log WHERE code = ?")) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new StoreException("logCount thất bại", e);
        }
    }

    /** Dùng cho kiểm thử: chạy một câu SQL tùy ý (ví dụ DROP TABLE để mô phỏng lỗi giữa giao dịch). */
    public void executeForTest(String sql) {
        try (Connection c = open(); Statement st = c.createStatement()) {
            st.executeUpdate(sql);
        } catch (SQLException e) {
            throw new StoreException("executeForTest thất bại", e);
        }
    }
}
