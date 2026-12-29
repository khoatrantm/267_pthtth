package ministock.net;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Buổi 5: UDP client có timeout và gửi lại (retry). Ghép cặp yêu cầu/phản hồi bằng id;
 * phản hồi trễ hoặc trùng của yêu cầu cũ (id khác) bị bỏ qua.
 */
public class UdpClient implements AutoCloseable {
    private final DatagramSocket socket;
    private final InetAddress server;
    private final int port;
    private final int timeoutMs;
    private final int maxAttempts;
    private final AtomicInteger seq = new AtomicInteger();
    private int lastAttempts;

    public UdpClient(String host, int port, int timeoutMs, int maxAttempts) throws IOException {
        this.socket = new DatagramSocket();
        this.server = InetAddress.getByName(host);
        this.port = port;
        this.timeoutMs = timeoutMs;
        this.maxAttempts = maxAttempts;
    }

    public int lastAttempts() { return lastAttempts; }

    // >>> call
    public String call(String command) throws IOException {
        String id = "r" + seq.incrementAndGet();
        byte[] data = (id + "|" + command).getBytes(StandardCharsets.UTF_8);
        byte[] buffer = new byte[2048];

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            lastAttempts = attempt;
            socket.send(new DatagramPacket(data, data.length, server, port));

            long deadline = System.currentTimeMillis() + timeoutMs;
            while (true) {
                int remain = (int) (deadline - System.currentTimeMillis());
                if (remain <= 0) break;                                   // hết thời gian chờ: gửi lại
                socket.setSoTimeout(remain);
                DatagramPacket reply = new DatagramPacket(buffer, buffer.length);
                try {
                    socket.receive(reply);
                } catch (SocketTimeoutException e) {
                    break;
                }
                String text = new String(reply.getData(), reply.getOffset(), reply.getLength(), StandardCharsets.UTF_8);
                if (text.startsWith(id + "|")) return text.substring(id.length() + 1);
                // id khác: phản hồi muộn của yêu cầu trước, bỏ qua và chờ tiếp
            }
        }
        throw new SocketTimeoutException("Không có phản hồi sau " + maxAttempts + " lần gửi");
    }
    // <<<

    @Override
    public void close() { socket.close(); }

    /** java ministock.net.UdpClient host port "GET SP01" */
    public static void main(String[] args) throws Exception {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 5001;
        String cmd = args.length > 2 ? args[2] : "PING";
        try (UdpClient c = new UdpClient(host, port, 1000, 3)) {
            System.out.println(c.call(cmd) + "   (sau " + c.lastAttempts() + " lần gửi)");
        } catch (SocketTimeoutException e) {
            System.err.println(e.getMessage());
        }
    }
}
