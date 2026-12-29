package ministock.net;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Buổi 5: khám phá dịch vụ bằng UDP. Gửi DISCOVER tới địa chỉ broadcast (hoặc một host cụ thể),
 * gom mọi phản hồi trong một khoảng thời gian, vì có thể có nhiều server trả lời.
 */
public class DiscoveryClient {
    // >>> discover
    public static List<String> discover(String target, int port, int waitMs) throws IOException {
        List<String> found = new ArrayList<>();
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setBroadcast(true);
            byte[] data = "d1|DISCOVER".getBytes(StandardCharsets.UTF_8);
            socket.send(new DatagramPacket(data, data.length, InetAddress.getByName(target), port));

            long end = System.currentTimeMillis() + waitMs;
            byte[] buffer = new byte[2048];
            while (System.currentTimeMillis() < end) {
                socket.setSoTimeout((int) Math.max(1, end - System.currentTimeMillis()));
                DatagramPacket reply = new DatagramPacket(buffer, buffer.length);
                try {
                    socket.receive(reply);
                } catch (SocketTimeoutException e) {
                    break;
                }
                String text = new String(reply.getData(), reply.getOffset(), reply.getLength(), StandardCharsets.UTF_8);
                // Địa chỉ nguồn của datagram phản hồi chính là địa chỉ máy server
                found.add(reply.getAddress().getHostAddress() + " " + text);
            }
        }
        return found;
    }
    // <<<

    /** java ministock.net.DiscoveryClient [địa chỉ broadcast hoặc host] [cổng UDP] */
    public static void main(String[] args) throws Exception {
        String target = args.length > 0 ? args[0] : "255.255.255.255";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 5001;
        List<String> servers = discover(target, port, 2000);
        if (servers.isEmpty()) System.out.println("Không tìm thấy MiniStock server nào");
        servers.forEach(s -> System.out.println("Tìm thấy: " + s));
    }
}
