package ministock.net;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Buổi 3: TCP client dòng lệnh. Dùng: java ministock.net.TcpClient [host] [port]
 * Đọc lệnh từ bàn phím (hoặc từ pipe), gửi từng dòng, in phản hồi.
 */
public class TcpClient {
    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 5000;

        try (Socket socket = new Socket(host, port);
             BufferedReader console = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))) {

            System.out.println("Đã kết nối " + host + ":" + port + ". Gõ lệnh (PING, GET SP01, LIST, QUIT...)");
            String request;
            while ((request = console.readLine()) != null) {
                out.write(request);
                out.write('\n');
                out.flush();

                String first = in.readLine();
                if (first == null) {
                    System.out.println("Server đã đóng kết nối");
                    break;
                }
                System.out.println("< " + first);
                readRest(request, first, in);
                if (request.strip().equalsIgnoreCase("QUIT")) break;
            }
        } catch (NumberFormatException e) {
            System.err.println("Cổng phải là số nguyên");
        } catch (IOException e) {
            System.err.println("Lỗi kết nối: " + e.getMessage());
        }
    }

    // >>> readRest
    /** LIST trả "OK n" rồi n dòng dữ liệu: client phải đọc đủ n dòng, nếu không sẽ lệch phản hồi. */
    static void readRest(String request, String first, BufferedReader in) throws IOException {
        if (request.strip().equalsIgnoreCase("LIST") && first.startsWith("OK ")) {
            int n = Integer.parseInt(first.substring(3).strip());
            for (int i = 0; i < n; i++) System.out.println("< " + in.readLine());
        }
    }
    // <<<
}
