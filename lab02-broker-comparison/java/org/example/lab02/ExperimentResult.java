package org.example.lab02;

public record ExperimentResult(
        String experiment,
        BrokerType broker,
        int messageSizeBytes,
        int targetRatePerSec,
        int durationSec,
        long sent,
        long processed,
        long producerErrors,
        long consumerErrors,
        double throughputMsgPerSec,
        double avgLatencyMs,
        double maxLatencyMs,
        double p95LatencyMs,
        long backlog,
        long lost,
        boolean degraded
) {
}
