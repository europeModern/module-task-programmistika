package org.example.lab03;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

public final class BenchmarkRunner {

    private final Connection connection;
    private final LoadGenerator loadGenerator;
    private final List<String> keys;
    private final List<BenchmarkResult> results = new ArrayList<>();

    public BenchmarkRunner(Connection connection, LoadGenerator loadGenerator, List<String> keys) {
        this.connection = connection;
        this.loadGenerator = loadGenerator;
        this.keys = keys;
    }

    public List<BenchmarkResult> runAll() throws Exception {
        for (CacheStrategyType strategyType : CacheStrategyType.values()) {
            System.out.println("=== Strategy: " + strategyType + " ===");
            Metrics metrics = new Metrics();
            try (RedisCache cache = Infrastructure.createRedis(metrics)) {
                ItemRepository repository = new ItemRepository(connection, metrics);
                CacheStrategy strategy = createStrategy(strategyType, repository, cache, metrics);
                for (WorkloadProfile profile : WorkloadProfile.values()) {
                    results.add(loadGenerator.run(strategy, profile, keys));
                    Thread.sleep(1000);
                }
            }
        }
        printTable();
        return List.copyOf(results);
    }

    private static CacheStrategy createStrategy(
            CacheStrategyType type,
            ItemRepository repository,
            RedisCache cache,
            Metrics metrics
    ) {
        return switch (type) {
            case CACHE_ASIDE -> new CacheAsideStrategy(repository, cache, metrics);
            case WRITE_THROUGH -> new WriteThroughStrategy(repository, cache, metrics);
            case WRITE_BACK -> new WriteBackStrategy(repository, cache, metrics);
        };
    }

    private void printTable() {
        System.out.println();
        System.out.println("| Strategy | Profile | Requests | Throughput | Avg ms | DB reads | DB writes | Hit rate | Pending before flush |");
        System.out.println("|---|---|---:|---:|---:|---:|---:|---:|---:|");
        for (BenchmarkResult result : results) {
            System.out.printf(
                    "| %s | %s | %d | %.0f | %.2f | %d | %d | %.1f%% | %d |%n",
                    result.strategy(),
                    result.profile().label(),
                    result.requests(),
                    result.throughputReqPerSec(),
                    result.avgLatencyMs(),
                    result.dbReads(),
                    result.dbWrites(),
                    result.hitRate() * 100,
                    result.pendingWritesBeforeFlush()
            );
        }
    }
}
