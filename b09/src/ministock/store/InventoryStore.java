package ministock.store;

import ministock.model.Product;
import ministock.model.SellResult;

import java.util.List;
import java.util.Optional;

/**
 * Hợp đồng truy cập kho hàng. Mọi lớp phía trên (giao thức, server) chỉ biết interface này,
 * nên có thể đổi cách lưu trữ (bộ nhớ, tệp, JDBC, RMI) mà không sửa phần còn lại.
 */
// >>> interface
public interface InventoryStore {
    Optional<Product> get(String code);

    /** Danh sách mặt hàng, sắp theo mã. */
    List<Product> list();

    /** @return false nếu mã đã tồn tại. */
    boolean add(Product p);

    /** Bán qty đơn vị. Thao tác phải nguyên tử (kiểm tra tồn và trừ tồn không bị xen ngang). */
    SellResult sell(String code, int qty);

    /** Nhập thêm hàng. @return false nếu không có mã này. */
    boolean restock(String code, int qty);
}
// <<<
