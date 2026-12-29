package ministock.rmi;

import ministock.model.Product;
import ministock.model.SellResult;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.Scanner;

/** Buổi 6: RMI client dòng lệnh. java ministock.rmi.RmiClient [host] [cổng registry] */
public class RmiClient {
    public static void main(String[] args) throws Exception {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 1099;

        // >>> lookup
        Registry registry = LocateRegistry.getRegistry(host, port);
        StockRemote stock = (StockRemote) registry.lookup(RmiServer.NAME);
        // <<<
        System.out.println("Đã kết nối StockService. Lệnh: list | get <mã> | sell <mã> <sl> | restock <mã> <sl> | quit");

        Scanner sc = new Scanner(System.in);
        while (sc.hasNextLine()) {
            String[] t = sc.nextLine().trim().split("\\s+");
            switch (t[0].toLowerCase()) {
                case "list" -> stock.list().forEach(p -> System.out.println(p.toLine()));
                case "get" -> {
                    Product p = stock.get(t[1]);                      // p là bản SAO được tuần tự hóa qua mạng
                    System.out.println(p == null ? "Không có mã " + t[1] : p.toLine());
                }
                case "sell" -> {
                    SellResult r = stock.sell(t[1], Integer.parseInt(t[2]));
                    System.out.println(r.isOk() ? "Đã bán, còn " + r.remaining() : "Không bán được: " + r.status());
                }
                case "restock" -> System.out.println(stock.restock(t[1], Integer.parseInt(t[2])) ? "Đã nhập" : "Không có mã");
                case "quit" -> { return; }
                default -> System.out.println("Lệnh không hợp lệ");
            }
        }
    }
}
