package ministock.model;

import java.io.Serializable;
import java.util.regex.Pattern;

/**
 * Một mặt hàng trong kho. Là record bất biến: mọi thay đổi tạo ra đối tượng mới.
 * Implements Serializable để dùng với ObjectStream (Buổi 2) và RMI (Buổi 6).
 */
public record Product(String code, String name, long price, int qty) implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final Pattern CODE = Pattern.compile("[A-Za-z0-9_-]{1,20}");

    // >>> validate
    public Product {
        if (code == null || !CODE.matcher(code).matches())
            throw new IllegalArgumentException("INVALID_CODE");
        if (name == null || name.isBlank() || name.length() > 100
                || name.contains("|") || name.contains("\n") || name.contains("\r"))
            throw new IllegalArgumentException("INVALID_NAME");
        if (price < 0) throw new IllegalArgumentException("INVALID_PRICE");
        if (qty < 0) throw new IllegalArgumentException("INVALID_QTY");
    }
    // <<<

    /** Dạng một dòng văn bản: code|name|price|qty (dùng cho giao thức và tệp dữ liệu). */
    public String toLine() {
        return code + "|" + name + "|" + price + "|" + qty;
    }

    // >>> fromLine
    public static Product fromLine(String line) {
        String[] f = line.split("\\|", -1);
        if (f.length != 4) throw new IllegalArgumentException("INVALID_FORMAT");
        try {
            return new Product(f[0].strip(), f[1].strip(),
                    Long.parseLong(f[2].strip()), Integer.parseInt(f[3].strip()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("INVALID_NUMBER");
        }
    }
    // <<<

    public Product withQty(int newQty) {
        return new Product(code, name, price, newQty);
    }
}
