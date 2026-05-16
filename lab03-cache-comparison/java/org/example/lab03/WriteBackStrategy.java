package org.example.lab03;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class WriteBackStrategy implements CacheStrategy {

    private final ItemRepository repository;
    private final RedisCache cache;
    private final Metrics metrics;
    private final Map<String, String> pending = new ConcurrentHashMap<>();

    public WriteBackStrategy(ItemRepository repository, RedisCache cache, Metrics metrics) {
        this.repository = repository;
        this.cache = cache;
        this.metrics = metrics;
    }

    @Override
    public String get(String key) throws Exception {
        Optional<String> cached = cache.get(key);
        if (cached.isPresent()) {
            return cached.get();
        }

        Optional<String> fromDb = repository.findByKey(key);
        if (fromDb.isEmpty()) {
            return null;
        }
        cache.put(key, fromDb.get());
        return fromDb.get();
    }

    @Override
    public void put(String key, String value) throws Exception {
        cache.put(key, value);
        pending.put(key, value);
        metrics.setPendingWrites(pending.size());
    }

    @Override
    public void prepareForTest() {
        pending.clear();
        cache.clear();
        metrics.setPendingWrites(0);
    }

    @Override
    public void afterTest() throws Exception {
        metrics.setPendingWrites(pending.size());
        System.out.printf("Write-Back pending writes before flush: %d%n", pending.size());
        flush();
        System.out.printf("Write-Back pending writes after flush: %d%n", pending.size());
    }

    public void flush() throws Exception {
        for (Map.Entry<String, String> entry : pending.entrySet()) {
            repository.upsert(entry.getKey(), entry.getValue());
        }
        pending.clear();
        metrics.setPendingWrites(0);
    }

    @Override
    public Metrics metrics() {
        return metrics;
    }

    @Override
    public CacheStrategyType type() {
        return CacheStrategyType.WRITE_BACK;
    }
}
