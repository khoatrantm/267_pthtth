package ministock.net;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Buổi 4: kiểm thử tải. Nhiều client cùng SELL một mặt hàng; sau đó kiểm tra
 * tồn kho còn lại = tồn ban đầu - số lần bán thành công. Sai lệch nghĩa là server có lỗi đồng bộ.
 * java ministock.net.LoadTest [host] [port] [số client] [số lệnh mỗi client] [mã hàng]
 */
public class LoadTest {
    public static void main(String[] args) throws Exception {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 5000;
        int clients = args.length > 2 ? Integer.parseInt(args[2]) : 20;
        int each = args.length > 3 ? Integer.parseInt(args[3]) : 10;
        String code = args.length > 4 ? args[4] : "SP01";

        int before = qty(host, port, code);
        AtomicInteger okCount = new AtomicInteger(), insufficient = new AtomicInteger(), errors = new AtomicInteger();

        List<Thread> threads = new ArrayList<>();
        long t0 = System.nanoTime();
        for (int i = 0; i < clients; i++) {
            Thread t = new Thread(() -> {
                try (Socket s = new Socket(host, port);
                     BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                     BufferedWriter out = new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8))) {
                    for (int k = 0; k < each; k++) {
                        out.write("SELL " + code + " 1\n");
                        out.flush();
                        String r = in.readLine();
                        if (r == null) { errors.incrementAndGet(); return; }
                        if (r.startsWith("OK")) okCount.incrementAndGet();
                        else if (r.contains("INSUFFICIENT_STOCK")) insufficient.incrementAndGet();
                        else errors.incrementAndGet();
                    }
                    out.write("QUIT\n");
                    out.flush();
                } catch (IOException e) {
                    errors.incrementAndGet();
                }
            });
            threads.add(t);
            t.start();
        }
        for (Thread t : threads) t.join();
        long ms = (System.nanoTime() - t0) / 1_000_000;

        int after = qty(host, port, code);
        boolean consistent = before - okCount.get() == after;
        System.out.printf("Tồn trước=%d, bán OK=%d, hết hàng=%d, lỗi=%d, tồn sau=%d, thời gian=%d ms%n",
                before, okCount.get(), insufficient.get(), errors.get(), after, ms);
        System.out.println(consistent ? "NHẤT QUÁN" : "SAI LỆCH: có lỗi đồng bộ trên server");
        System.exit(consistent && errors.get() == 0 ? 0 : 1);
    }

    private static int qty(String host, int port, String code) throws IOException {
        try (Socket s = new Socket(host, port);
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             BufferedWriter out = new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8))) {
            out.write("GET " + code + "\n");
            out.flush();
            String r = in.readLine();
            if (r == null || !r.startsWith("OK ")) throw new IOException("Không đọc được tồn kho: " + r);
            return Integer.parseInt(r.substring(3).split("\\|")[3]);
        }
    }
}
