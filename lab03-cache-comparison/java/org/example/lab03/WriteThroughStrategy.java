package org.example.lab03;

import java.util.Optional;

public final class WriteThroughStrategy implements CacheStrategy {

    private final ItemRepository repository;
    private final RedisCache cache;
    private final Metrics metrics;

    public WriteThroughStrategy(ItemRepository repository, RedisCache cache, Metrics metrics) {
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
        repository.upsert(key, value);
        cache.put(key, value);
    }

    @Override
    public void prepareForTest() {
        cache.clear();
    }

    @Override
    public void afterTest() {
    }

    @Override
    public Metrics metrics() {
        return metrics;
    }

    @Override
    public CacheStrategyType type() {
        return CacheStrategyType.WRITE_THROUGH;
    }
}
