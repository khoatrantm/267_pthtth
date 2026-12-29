package ministock.net;

import ministock.proto.Protocol;
import ministock.store.MemoryStore;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Buổi 3: TCP server PHỤC VỤ TUẦN TỰ. Tại một thời điểm chỉ phục vụ một client;
 * các client khác phải chờ trong hàng đợi kết nối của hệ điều hành.
 */
public class TcpServer {
    // >>> main
    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 5000;
        Protocol protocol = new Protocol(MemoryStore.withSampleData());

        try (ServerSocket server = new ServerSocket(port)) {
            System.out.println("MiniStock TCP server (tuần tự) đang lắng nghe cổng " + port);
            while (true) {
                try (Socket socket = server.accept()) {
                    System.out.println("Kết nối từ " + socket.getRemoteSocketAddress());
                    serve(socket, protocol);
                } catch (IOException e) {
                    System.err.println("Lỗi phiên làm việc: " + e.getMessage());
                }
            }
        }
    }
    // <<<

    // >>> serve
    static void serve(Socket socket, Protocol protocol) throws IOException {
        BufferedReader in = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        BufferedWriter out = new BufferedWriter(
                new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));

        String line;
        while ((line = in.readLine()) != null) {            // null = client đã đóng kết nối
            Protocol.Response r = protocol.handle(line);
            for (String l : r.lines()) {
                out.write(l);
                out.write('\n');                             // dấu hết dòng của giao thức
            }
            out.flush();                                     // không flush thì client chờ mãi
            if (r.close()) break;
        }
    }
    // <<<
}
