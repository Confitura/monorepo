package pl.confitura.jelatyna.platform.web;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/** Fixed-window per-key rate limiter (permits per window, e.g. requests per minute). */
public class RateLimiter {

    private record Window(long index, AtomicInteger count) {
    }

    private final int permitsPerWindow;
    private final long windowMillis;
    private final Clock clock;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final AtomicLong lastSweptWindow = new AtomicLong(-1);

    public RateLimiter(int permitsPerWindow, Duration window, Clock clock) {
        this.permitsPerWindow = permitsPerWindow;
        this.windowMillis = window.toMillis();
        this.clock = clock;
    }

    /** @return true if a permit was granted, false if the key is over its budget. */
    public boolean tryAcquire(String key) {
        long index = clock.millis() / windowMillis;
        sweepStaleWindows(index);
        Window window = windows.compute(key, (k, existing) ->
                (existing == null || existing.index() != index)
                        ? new Window(index, new AtomicInteger(0))
                        : existing);
        return window.count().incrementAndGet() <= permitsPerWindow;
    }

    /** Drops previous windows once per window, bounding the map to active callers. */
    private void sweepStaleWindows(long index) {
        if (lastSweptWindow.getAndSet(index) != index) {
            windows.values().removeIf(w -> w.index() != index);
        }
    }
}
