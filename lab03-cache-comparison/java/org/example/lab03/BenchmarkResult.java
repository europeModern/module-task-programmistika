package org.example.lab03;

public record BenchmarkResult(
        CacheStrategyType strategy,
        WorkloadProfile profile,
        long requests,
        double throughputReqPerSec,
        double avgLatencyMs,
        long dbReads,
        long dbWrites,
        double hitRate,
        long pendingWritesBeforeFlush
) {
}
