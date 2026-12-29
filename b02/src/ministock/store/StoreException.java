package ministock.store;

/** Lỗi hạ tầng của kho (mất kết nối CSDL, mất RMI, lỗi ghi tệp...). Khác với lỗi nghiệp vụ. */
public class StoreException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public StoreException(String message) { super(message); }
    public StoreException(String message, Throwable cause) { super(message, cause); }
}
