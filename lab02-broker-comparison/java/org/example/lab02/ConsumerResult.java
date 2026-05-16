package org.example.lab02;

public record ConsumerResult(
        long processed,
        long errors,
        double avgLatencyMs,
        double maxLatencyMs,
        double p95LatencyMs,
        long backlog
) {
}
