package org.example.lab03;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public final class Metrics {

    private final AtomicLong requests = new AtomicLong();
    private final AtomicLong cacheHits = new AtomicLong();
    private final AtomicLong cacheMisses = new AtomicLong();
    private final AtomicLong dbReads = new AtomicLong();
    private final AtomicLong dbWrites = new AtomicLong();
    private final AtomicLong pendingWrites = new AtomicLong();
    private final List<Long> latenciesNs = Collections.synchronizedList(new ArrayList<>());

    public void reset() {
        requests.set(0);
        cacheHits.set(0);
        cacheMisses.set(0);
        dbReads.set(0);
        dbWrites.set(0);
        pendingWrites.set(0);
        latenciesNs.clear();
    }

    public void recordRequest(long latencyNs) {
        requests.incrementAndGet();
        latenciesNs.add(latencyNs);
    }

    public void hit() {
        cacheHits.incrementAndGet();
    }

    public void miss() {
        cacheMisses.incrementAndGet();
    }

    public void dbRead() {
        dbReads.incrementAndGet();
    }

    public void dbWrite() {
        dbWrites.incrementAndGet();
    }

    public void setPendingWrites(long value) {
        pendingWrites.set(value);
    }

    public long requests() {
        return requests.get();
    }

    public long cacheHits() {
        return cacheHits.get();
    }

    public long cacheMisses() {
        return cacheMisses.get();
    }

    public long dbReads() {
        return dbReads.get();
    }

    public long dbWrites() {
        return dbWrites.get();
    }

    public long pendingWrites() {
        return pendingWrites.get();
    }

    public double hitRate() {
        long hits = cacheHits.get();
        long misses = cacheMisses.get();
        long total = hits + misses;
        return total == 0 ? 0 : (double) hits / total;
    }

    public double avgLatencyMs() {
        if (latenciesNs.isEmpty()) {
            return 0;
        }
        long sum = 0;
        for (long value : latenciesNs) {
            sum += value;
        }
        return sum / (double) latenciesNs.size() / 1_000_000.0;
    }

    public double throughputReqPerSec(long durationMs) {
        if (durationMs == 0) {
            return 0;
        }
        return requests.get() / (durationMs / 1000.0);
    }
}
