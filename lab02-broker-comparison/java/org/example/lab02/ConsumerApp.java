package org.example.lab02;

public final class ConsumerApp {

    private ConsumerApp() {
    }

    public static void run(int durationSec) throws Exception {
        BrokerType brokerType = BrokerType.valueOf(System.getenv().getOrDefault("BROKER_TYPE", "RABBITMQ"));
        int targetRatePerSec = Integer.parseInt(System.getenv().getOrDefault("TARGET_RATE_PER_SEC", "5000"));
        long expectedMessages = (long) targetRatePerSec * durationSec * 2L;

        try (Broker broker = BrokerFactory.create(brokerType)) {
            Consumer consumer = new Consumer(broker);
            ConsumerResult result = consumer.run(durationSec + 5, expectedMessages);
            System.out.printf(
                    "Consumer finished: processed=%d, errors=%d, avgMs=%.1f, p95Ms=%.1f, backlog=%d%n",
                    result.processed(),
                    result.errors(),
                    result.avgLatencyMs(),
                    result.p95LatencyMs(),
                    result.backlog()
            );
        }
    }
}
