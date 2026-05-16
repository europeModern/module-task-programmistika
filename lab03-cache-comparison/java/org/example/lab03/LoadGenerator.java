package org.example.lab03;

import java.util.List;
import java.util.Random;

public final class LoadGenerator {

    private final int totalRequests;
    private final long seed;

    public LoadGenerator(int totalRequests, long seed) {
        this.totalRequests = totalRequests;
        this.seed = seed;
    }

    public BenchmarkResult run(CacheStrategy strategy, WorkloadProfile profile, List<String> keys) throws Exception {
        Metrics metrics = strategy.metrics();
        metrics.reset();
        strategy.prepareForTest();

        Random random = new Random(seed);
        long pendingBeforeFlush = 0;
        long startNanos = System.nanoTime();

        System.out.printf(
                "LoadGenerator start: strategy=%s profile=%s requests=%d readRatio=%.0f%%%n",
                strategy.type(),
                profile.label(),
                totalRequests,
                profile.readRatio() * 100
        );

        for (int i = 0; i < totalRequests; i++) {
            String key = keys.get(random.nextInt(keys.size()));
            long requestStart = System.nanoTime();

            if (random.nextDouble() < profile.readRatio()) {
                strategy.get(key);
            } else {
                strategy.put(key, "updated-" + i);
            }

            metrics.recordRequest(System.nanoTime() - requestStart);
        }

        if (strategy instanceof WriteBackStrategy writeBack) {
            pendingBeforeFlush = writeBack.metrics().pendingWrites();
        }

        strategy.afterTest();
        long durationMs = (System.nanoTime() - startNanos) / 1_000_000;

        BenchmarkResult result = new BenchmarkResult(
                strategy.type(),
                profile,
                metrics.requests(),
                metrics.throughputReqPerSec(durationMs),
                metrics.avgLatencyMs(),
                metrics.dbReads(),
                metrics.dbWrites(),
                metrics.hitRate(),
                pendingBeforeFlush
        );

        System.out.printf(
                "LoadGenerator done: strategy=%s profile=%s throughput=%.0f req/s avgLatency=%.2f ms dbReads=%d dbWrites=%d hitRate=%.1f%%%n",
                result.strategy(),
                result.profile().label(),
                result.throughputReqPerSec(),
                result.avgLatencyMs(),
                result.dbReads(),
                result.dbWrites(),
                result.hitRate() * 100
        );

        return result;
    }
}
