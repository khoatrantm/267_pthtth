package ministock.net;

import ministock.proto.LineIO;
import ministock.proto.Protocol;
import ministock.proto.Stats;
import ministock.store.FileStore;
import ministock.store.InventoryStore;
import ministock.store.MemoryStore;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Buổi 4: TCP server NHIỀU CLIENT với thread pool có giới hạn.
 * Khi hết luồng: trả "ERR SERVER_BUSY" và đóng ngay (từ chối có kiểm soát), thay vì để client treo.
 */
public class PooledTcpServer implements AutoCloseable {
    private final int port;
    private final Protocol protocol;
    private final Stats stats;
    private final int maxClients;
    private final int timeoutMs;
    private Consumer<String> log = System.out::println;

    private ServerSocket server;
    private ExecutorService pool;

    public PooledTcpServer(int port, Protocol protocol, Stats stats, int maxClients, int timeoutMs) {
        this.port = port;
        this.protocol = protocol;
        this.stats = stats;
        this.maxClients = maxClients;
        this.timeoutMs = timeoutMs;
    }

    public PooledTcpServer quiet() { this.log = s -> { }; return this; }

    // >>> start
    public void start() throws IOException {
        server = new ServerSocket(port);
        // SynchronousQueue: không xếp hàng chờ; hết luồng thì execute() ném RejectedExecutionException
        pool = new ThreadPoolExecutor(maxClients, maxClients, 0L, TimeUnit.MILLISECONDS, new SynchronousQueue<>());
        Thread acceptor = new Thread(this::acceptLoop, "accept");
        acceptor.setDaemon(true);
        acceptor.start();
        log.accept("MiniStock TCP server (thread pool " + maxClients + ") đang lắng nghe cổng " + port());
    }

    private void acceptLoop() {
        while (!server.isClosed()) {
            try {
                Socket socket = server.accept();
                try {
                    pool.execute(() -> serve(socket));
                } catch (RejectedExecutionException e) {
                    rejectBusy(socket);
                }
            } catch (IOException e) {
                if (!server.isClosed()) log.accept("Lỗi accept: " + e.getMessage());
            }
        }
    }
    // <<<

    public int port() { return server.getLocalPort(); }

    private void rejectBusy(Socket socket) {
        try (socket; BufferedWriter out = writer(socket)) {
            LineIO.writeLine(out, "ERR SERVER_BUSY");
            out.flush();
        } catch (IOException ignored) {
        }
    }

    // >>> serve
    private void serve(Socket socket) {
        String who = String.valueOf(socket.getRemoteSocketAddress());
        stats.clientConnected();
        log.accept("+ " + who);
        try (socket;
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             BufferedWriter out = writer(socket)) {
            socket.setSoTimeout(timeoutMs);                         // client im lặng quá lâu thì ngắt
            try {
                String line;
                while ((line = LineIO.readLine(in, Protocol.MAX_LINE)) != null) {
                    Protocol.Response r = protocol.handle(line);
                    for (String l : r.lines()) LineIO.writeLine(out, l);
                    out.flush();
                    if (r.close()) break;
                }
            } catch (SocketTimeoutException e) {
                bestEffort(out, "ERR TIMEOUT");
            } catch (LineIO.LineTooLongException e) {
                bestEffort(out, "ERR LINE_TOO_LONG");
            }
        } catch (IOException e) {
            log.accept("! " + who + ": " + e.getMessage());          // client ngắt đột ngột: chỉ ghi log
        } finally {
            stats.clientDisconnected();
            log.accept("- " + who);
        }
    }
    // <<<

    private static BufferedWriter writer(Socket s) throws IOException {
        return new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8));
    }

    private static void bestEffort(BufferedWriter out, String line) {
        try {
            LineIO.writeLine(out, line);
            out.flush();
        } catch (IOException ignored) {
        }
    }

    @Override
    public void close() {
        try { server.close(); } catch (IOException ignored) { }
        pool.shutdownNow();
    }

    /** java ministock.net.PooledTcpServer [port] [maxClients] [tệp dữ liệu] */
    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 5000;
        int max = args.length > 1 ? Integer.parseInt(args[1]) : 20;
        InventoryStore store = args.length > 2 ? new FileStore(Path.of(args[2])) : MemoryStore.withSampleData();
        Stats stats = new Stats();
        new PooledTcpServer(port, new Protocol(store, stats), stats, max, 30_000).start();
        Thread.currentThread().join();                             // giữ chương trình chạy
    }
}
