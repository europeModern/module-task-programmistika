package org.example.lab02;

public class Main {

    public static void main(String[] args) throws Exception {
        int durationSec = Integer.parseInt(System.getenv().getOrDefault("TEST_DURATION_SEC", "10"));
        String mode = System.getenv().getOrDefault("MODE", "benchmark");

        switch (mode) {
            case "producer" -> ProducerApp.run(durationSec);
            case "consumer" -> ConsumerApp.run(durationSec);
            default -> new BenchmarkRunner(durationSec).runAll();
        }
    }
}
