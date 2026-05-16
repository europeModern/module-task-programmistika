package org.example.lab02;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Consumer {

    private final Broker broker;

    public Consumer(Broker broker) {
        this.broker = broker;
    }

    public ConsumerResult run(int listenDurationSec, long expectedMessages) throws Exception {
        long processed = 0;
        long errors = 0;
        List<Long> latenciesNs = new ArrayList<>();
        long startNanos = System.nanoTime();
        long endNanos = startNanos + listenDurationSec * 1_000_000_000L;

        while (System.nanoTime() < endNanos) {
            byte[] raw;
            try {
                raw = broker.consume(100);
            } catch (Exception e) {
                errors++;
                continue;
            }

            if (raw == null) {
                continue;
            }

            try {
                BenchmarkMessage message = BenchmarkMessage.deserialize(raw);
                long latencyNs = System.nanoTime() - message.sentAtNanos();
                latenciesNs.add(latencyNs);
                processed++;
            } catch (Exception e) {
                errors++;
            }
        }

        long backlog = broker.queueDepth();
        return new ConsumerResult(
                processed,
                errors,
                averageMs(latenciesNs),
                maxMs(latenciesNs),
                percentileMs(latenciesNs, 95),
                backlog
        );
    }

    private static double averageMs(List<Long> latenciesNs) {
        if (latenciesNs.isEmpty()) {
            return 0;
        }
        long sum = 0;
        for (long value : latenciesNs) {
            sum += value;
        }
        return sum / (double) latenciesNs.size() / 1_000_000.0;
    }

    private static double maxMs(List<Long> latenciesNs) {
        if (latenciesNs.isEmpty()) {
            return 0;
        }
        return Collections.max(latenciesNs) / 1_000_000.0;
    }

    private static double percentileMs(List<Long> latenciesNs, int percentile) {
        if (latenciesNs.isEmpty()) {
            return 0;
        }
        List<Long> sorted = new ArrayList<>(latenciesNs);
        Collections.sort(sorted);
        int index = Math.min(sorted.size() - 1, (int) Math.ceil(percentile / 100.0 * sorted.size()) - 1);
        return sorted.get(Math.max(0, index)) / 1_000_000.0;
    }
}
