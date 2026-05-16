package org.example.lab02;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public final class BenchmarkRunner {

    private final int durationSec;
    private final List<ExperimentResult> results = new ArrayList<>();

    public BenchmarkRunner(int durationSec) {
        this.durationSec = durationSec;
    }

    public List<ExperimentResult> runAll() throws Exception {
        System.out.println("=== Experiment 1: basic comparison ===");
        runPair("basic", 1024, 5000);

        System.out.println("=== Experiment 2: message size ===");
        for (int size : List.of(128, 1024, 10_240, 102_400)) {
            runPair("message-size", size, 5000);
        }

        System.out.println("=== Experiment 3: flow intensity ===");
        for (int rate : List.of(1000, 5000, 10_000)) {
            runPair("flow-intensity", 1024, rate);
        }

        printTable();
        return List.copyOf(results);
    }

    private void runPair(String experiment, int messageSizeBytes, int targetRatePerSec) throws Exception {
        for (BrokerType brokerType : BrokerType.values()) {
            results.add(runExperiment(experiment, brokerType, messageSizeBytes, targetRatePerSec));
            Thread.sleep(2000);
        }
    }

    private ExperimentResult runExperiment(
            String experiment,
            BrokerType brokerType,
            int messageSizeBytes,
            int targetRatePerSec
    ) throws Exception {
        try (Broker producerBroker = BrokerFactory.create(brokerType);
             Broker consumerBroker = BrokerFactory.create(brokerType)) {
            producerBroker.purge();
            consumerBroker.purge();

            AtomicReference<ConsumerResult> consumerResultRef = new AtomicReference<>();
            Thread consumerThread = new Thread(() -> {
                try {
                    Consumer consumer = new Consumer(consumerBroker);
                    consumerResultRef.set(consumer.run(durationSec + 5, (long) targetRatePerSec * durationSec * 2L));
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            consumerThread.start();
            Thread.sleep(1000);

            Producer producer = new Producer(producerBroker);
            ProducerResult producerResult = producer.run(messageSizeBytes, targetRatePerSec, durationSec);

            consumerThread.join((durationSec + 10) * 1000L);
            ConsumerResult consumerResult = consumerResultRef.get();
            if (consumerResult == null) {
                throw new IllegalStateException("Consumer did not finish");
            }

            long lost = Math.max(0, producerResult.sent() - consumerResult.processed());
            double throughput = consumerResult.processed() / (producerResult.durationMs() / 1000.0);
            boolean degraded = isDegraded(producerResult, consumerResult, lost);

            ExperimentResult result = new ExperimentResult(
                    experiment,
                    brokerType,
                    messageSizeBytes,
                    targetRatePerSec,
                    durationSec,
                    producerResult.sent(),
                    consumerResult.processed(),
                    producerResult.errors(),
                    consumerResult.errors(),
                    throughput,
                    consumerResult.avgLatencyMs(),
                    consumerResult.maxLatencyMs(),
                    consumerResult.p95LatencyMs(),
                    consumerResult.backlog(),
                    lost,
                    degraded
            );

            System.out.printf(
                    "%s | %s | size=%d | rate=%d | sent=%d | processed=%d | lost=%d | %.0f msg/s | p95=%.1f ms | degraded=%s%n",
                    experiment,
                    brokerType,
                    messageSizeBytes,
                    targetRatePerSec,
                    result.sent(),
                    result.processed(),
                    result.lost(),
                    result.throughputMsgPerSec(),
                    result.p95LatencyMs(),
                    result.degraded()
            );

            return result;
        }
    }

    private static boolean isDegraded(ProducerResult producer, ConsumerResult consumer, long lost) {
        if (producer.errors() > 0 || consumer.errors() > 0) {
            return true;
        }
        if (producer.sent() == 0) {
            return true;
        }
        if (consumer.processed() < producer.sent() * 0.9) {
            return true;
        }
        if (consumer.p95LatencyMs() > 1000) {
            return true;
        }
        return consumer.backlog() > 100;
    }

    private void printTable() {
        System.out.println();
        System.out.println("| Experiment | Broker | Size (B) | Rate | Sent | Processed | Lost | Throughput | Avg ms | P95 ms | Backlog | Degraded |");
        System.out.println("|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|");
        for (ExperimentResult result : results) {
            System.out.printf(
                    "| %s | %s | %d | %d | %d | %d | %d | %.0f | %.1f | %.1f | %d | %s |%n",
                    result.experiment(),
                    result.broker(),
                    result.messageSizeBytes(),
                    result.targetRatePerSec(),
                    result.sent(),
                    result.processed(),
                    result.lost(),
                    result.throughputMsgPerSec(),
                    result.avgLatencyMs(),
                    result.p95LatencyMs(),
                    result.backlog(),
                    result.degraded() ? "yes" : "no"
            );
        }
    }
}
