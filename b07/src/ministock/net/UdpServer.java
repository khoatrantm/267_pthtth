package ministock.net;

import ministock.proto.Protocol;
import ministock.store.MemoryStore;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Pattern;

/**
 * Buổi 5: UDP server tra cứu. Mỗi datagram là một yêu cầu độc lập: "id|lệnh".
 * Phản hồi mang lại đúng id để client ghép cặp, vì UDP không đảm bảo thứ tự và có thể trùng lặp.
 *
 * Chỉ nhận lệnh IDEMPOTENT (gửi lại nhiều lần không đổi kết quả): PING, GET, DISCOVER.
 * SELL/ADD/RESTOCK bị từ chối vì client gửi lại khi mất gói sẽ bán hai lần.
 */
public class UdpServer implements AutoCloseable {
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9]{1,16}");
    private static final int MAX_PAYLOAD = 1024;

    private final DatagramSocket socket;
    private final Protocol protocol;
    private final int tcpPort;
    private final double dropRate;
    private final Random rnd = new Random();
    private volatile boolean running = true;

    public UdpServer(int port, Protocol protocol, int tcpPort, double dropRate) throws SocketException {
        this.socket = new DatagramSocket(port);
        this.protocol = protocol;
        this.tcpPort = tcpPort;
        this.dropRate = dropRate;
    }

    public int port() { return socket.getLocalPort(); }

    public void start() {
        Thread t = new Thread(this::loop, "udp-server");
        t.setDaemon(true);
        t.start();
    }

    // >>> loop
    private void loop() {
        byte[] buffer = new byte[2048];
        while (running) {
            DatagramPacket request = new DatagramPacket(buffer, buffer.length);
            try {
                socket.receive(request);
            } catch (IOException e) {
                if (running) System.err.println("UDP receive: " + e.getMessage());
                continue;
            }
            if (dropRate > 0 && rnd.nextDouble() < dropRate) continue;      // mô phỏng mất gói để thử retry

            // Phải dùng getOffset()/getLength(): buffer dài 2048 nhưng dữ liệu thật thường ngắn hơn
            String text = new String(request.getData(), request.getOffset(), request.getLength(), StandardCharsets.UTF_8);
            byte[] reply = handle(text).getBytes(StandardCharsets.UTF_8);
            try {
                socket.send(new DatagramPacket(reply, reply.length, request.getSocketAddress()));
            } catch (IOException e) {
                System.err.println("UDP send: " + e.getMessage());
            }
        }
    }
    // <<<

    // >>> handle
    String handle(String text) {
        int bar = text.indexOf('|');
        if (bar <= 0 || !ID.matcher(text.substring(0, bar)).matches()) return "ERR INVALID_FORMAT";
        String id = text.substring(0, bar);
        if (text.length() > MAX_PAYLOAD) return id + "|ERR LINE_TOO_LONG";

        String cmd = text.substring(bar + 1).strip();
        String name = cmd.split("\\s+", 2)[0].toUpperCase(Locale.ROOT);
        String response;
        switch (name) {
            case "PING", "GET" -> response = protocol.handle(cmd).lines().get(0);
            case "DISCOVER" -> response = "OK STOCK tcp=" + tcpPort + " v=1";
            case "ADD", "SELL", "RESTOCK" -> response = "ERR UDP_READONLY";
            case "LIST" -> response = "ERR NOT_SUPPORTED";
            default -> response = "ERR UNKNOWN_COMMAND";
        }
        return id + "|" + response;
    }
    // <<<

    @Override
    public void close() {
        running = false;
        socket.close();
    }

    /** java ministock.net.UdpServer [udpPort] [tcpPort] [tỉ lệ mất gói 0..1] */
    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 5001;
        int tcp = args.length > 1 ? Integer.parseInt(args[1]) : 5000;
        double drop = args.length > 2 ? Double.parseDouble(args[2]) : 0.0;
        UdpServer s = new UdpServer(port, new Protocol(MemoryStore.withSampleData()), tcp, drop);
        s.start();
        System.out.println("MiniStock UDP server cổng " + s.port() + ", mất gói giả lập " + drop);
        Thread.currentThread().join();
    }
}
