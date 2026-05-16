package org.example.lab02;

public final class BrokerFactory {

    private BrokerFactory() {
    }

    public static Broker create(BrokerType type) throws Exception {
        int attempts = Integer.parseInt(env("BROKER_CONNECT_RETRIES", "30"));
        long delayMs = Long.parseLong(env("BROKER_CONNECT_DELAY_MS", "2000"));

        Exception lastError = null;
        for (int attempt = 1; attempt <= attempts; attempt++) {
            try {
                return createOnce(type);
            } catch (Exception e) {
                lastError = e;
                if (attempt < attempts) {
                    Thread.sleep(delayMs);
                }
            }
        }
        throw lastError;
    }

    private static Broker createOnce(BrokerType type) throws Exception {
        return switch (type) {
            case RABBITMQ -> new RabbitMqBroker(
                    env("RABBITMQ_HOST", "localhost"),
                    Integer.parseInt(env("RABBITMQ_PORT", "5672")),
                    env("RABBITMQ_USER", "guest"),
                    env("RABBITMQ_PASSWORD", "guest")
            );
            case REDIS -> new RedisBroker(
                    env("REDIS_HOST", "localhost"),
                    Integer.parseInt(env("REDIS_PORT", "6379"))
            );
        };
    }

    private static String env(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
