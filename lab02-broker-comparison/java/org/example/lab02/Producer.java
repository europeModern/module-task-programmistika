package org.example.lab02;

public final class Producer {

    private final Broker broker;

    public Producer(Broker broker) {
        this.broker = broker;
    }

    public ProducerResult run(int messageSizeBytes, int targetRatePerSec, int durationSec) throws Exception {
        long sent = 0;
        long errors = 0;
        long startNanos = System.nanoTime();
        long endNanos = startNanos + durationSec * 1_000_000_000L;
        long intervalNanos = 1_000_000_000L / Math.max(1, targetRatePerSec);
        long nextSendNanos = startNanos;
        long messageId = 0;

        byte[] payload = BenchmarkMessage.createPayload(messageSizeBytes);

        while (System.nanoTime() < endNanos) {
            long now = System.nanoTime();
            if (now < nextSendNanos) {
                Thread.sleep(Math.max(0, (nextSendNanos - now) / 1_000_000));
                continue;
            }

            BenchmarkMessage message = new BenchmarkMessage(
                    messageId++,
                    System.nanoTime(),
                    payload
            );

            try {
                broker.publish(message.serialize());
                sent++;
            } catch (Exception e) {
                errors++;
            }

            nextSendNanos += intervalNanos;
        }

        long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
        return new ProducerResult(sent, errors, durationMs);
    }
}
