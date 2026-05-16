package org.example.lab02;

public final class ProducerApp {

    private ProducerApp() {
    }

    public static void run(int durationSec) throws Exception {
        BrokerType brokerType = BrokerType.valueOf(System.getenv().getOrDefault("BROKER_TYPE", "RABBITMQ"));
        int messageSizeBytes = Integer.parseInt(System.getenv().getOrDefault("MESSAGE_SIZE_BYTES", "1024"));
        int targetRatePerSec = Integer.parseInt(System.getenv().getOrDefault("TARGET_RATE_PER_SEC", "5000"));

        try (Broker broker = BrokerFactory.create(brokerType)) {
            broker.purge();
            Producer producer = new Producer(broker);
            ProducerResult result = producer.run(messageSizeBytes, targetRatePerSec, durationSec);
            System.out.printf("Producer finished: sent=%d, errors=%d, durationMs=%d%n",
                    result.sent(), result.errors(), result.durationMs());
        }
    }
}
