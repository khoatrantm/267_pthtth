package ministock.demo;

import ministock.model.Product;
import ministock.model.SellResult;
import ministock.store.InventoryStore;
import ministock.store.MemoryStore;

import java.util.Scanner;

/** Buổi 1: ứng dụng dòng lệnh chạy cục bộ trên một máy, chưa có mạng. Điểm xuất phát của cả học phần. */
public class LocalApp {
    public static void main(String[] args) {
        InventoryStore store = MemoryStore.withSampleData();
        Scanner sc = new Scanner(System.in);
        System.out.println("MiniStock cục bộ. Lệnh: list | get <mã> | sell <mã> <sl> | restock <mã> <sl> | quit");
        while (true) {
            System.out.print("> ");
            if (!sc.hasNextLine()) break;
            String[] t = sc.nextLine().trim().split("\\s+");
            switch (t[0].toLowerCase()) {
                case "list" -> store.list().forEach(p -> System.out.println(p.toLine()));
                case "get" -> System.out.println(t.length > 1
                        ? store.get(t[1]).map(Product::toLine).orElse("Không có mã " + t[1]) : "Thiếu mã");
                case "sell" -> {
                    if (t.length < 3) { System.out.println("Cú pháp: sell <mã> <sl>"); break; }
                    SellResult r = store.sell(t[1], Integer.parseInt(t[2]));
                    System.out.println(r.isOk() ? "Đã bán, còn " + r.remaining() : "Không bán được: " + r.status());
                }
                case "restock" -> System.out.println(store.restock(t[1], Integer.parseInt(t[2])) ? "Đã nhập" : "Không có mã");
                case "quit" -> { return; }
                default -> System.out.println("Lệnh không hợp lệ");
            }
        }
    }
}
