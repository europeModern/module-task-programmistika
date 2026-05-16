package org.example.lab03;

import java.util.List;

public class Main {

    public static void main(String[] args) throws Exception {
        String mode = System.getenv().getOrDefault("MODE", "benchmark");
        if ("application".equals(mode)) {
            ApplicationServer.run();
            return;
        }

        Infrastructure.waitForServices();

        int totalRequests = Integer.parseInt(System.getenv().getOrDefault("TOTAL_REQUESTS", "10000"));
        long seed = Long.parseLong(System.getenv().getOrDefault("RANDOM_SEED", "42"));

        try (var connection = Database.getConnection()) {
            List<String> keys = Infrastructure.loadKeys(connection);
            LoadGenerator loadGenerator = new LoadGenerator(totalRequests, seed);
            BenchmarkRunner runner = new BenchmarkRunner(connection, loadGenerator, keys);
            runner.runAll();
        }
    }
}
