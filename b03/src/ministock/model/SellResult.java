package ministock.model;

import java.io.Serializable;

/** Kết quả của thao tác bán hàng. Lỗi nghiệp vụ trả về bằng giá trị, không bằng ngoại lệ. */
public record SellResult(Status status, int remaining) implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Status { OK, NOT_FOUND, INSUFFICIENT_STOCK }

    public static SellResult ok(int remaining) { return new SellResult(Status.OK, remaining); }
    public static SellResult notFound() { return new SellResult(Status.NOT_FOUND, 0); }
    public static SellResult insufficient(int remaining) { return new SellResult(Status.INSUFFICIENT_STOCK, remaining); }

    public boolean isOk() { return status == Status.OK; }
}
