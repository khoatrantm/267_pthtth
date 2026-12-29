package ministock.rmi;

import ministock.model.Product;
import ministock.model.SellResult;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Buổi 6: giao diện từ xa. Mọi phương thức phải khai báo RemoteException.
 * Tham số và giá trị trả về là đối tượng Serializable (Product, SellResult, ArrayList) được SAO CHÉP sang bên kia.
 * Lỗi nghiệp vụ trả bằng giá trị (SellResult), còn RemoteException chỉ dành cho lỗi mạng/phía từ xa.
 */
// >>> interface
public interface StockRemote extends Remote {
    Product get(String code) throws RemoteException;            // null nếu không có mã
    List<Product> list() throws RemoteException;
    boolean add(Product p) throws RemoteException;
    SellResult sell(String code, int qty) throws RemoteException;
    boolean restock(String code, int qty) throws RemoteException;
}
// <<<
