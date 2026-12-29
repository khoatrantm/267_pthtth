package ministock.proto;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/** Bộ đếm dùng chung giữa các luồng. AtomicInteger/AtomicLong an toàn mà không cần synchronized. */
public class Stats {
    private final AtomicInteger active = new AtomicInteger();
    private final AtomicLong requests = new AtomicLong();

    public void clientConnected() { active.incrementAndGet(); }
    public void clientDisconnected() { active.decrementAndGet(); }
    public void countRequest() { requests.incrementAndGet(); }
    public int active() { return active.get(); }
    public long requests() { return requests.get(); }
}
