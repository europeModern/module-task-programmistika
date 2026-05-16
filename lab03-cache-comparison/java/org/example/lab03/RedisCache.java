package org.example.lab03;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

import java.util.Optional;

public final class RedisCache implements AutoCloseable {

    private final JedisPool pool;
    private final Metrics metrics;

    public RedisCache(String host, int port, Metrics metrics) {
        JedisPoolConfig config = new JedisPoolConfig();
        config.setMaxTotal(32);
        this.pool = new JedisPool(config, host, port, 2000);
        this.metrics = metrics;
    }

    public Optional<String> get(String key) {
        try (Jedis jedis = pool.getResource()) {
            String value = jedis.get(cacheKey(key));
            if (value == null) {
                metrics.miss();
                return Optional.empty();
            }
            metrics.hit();
            return Optional.of(value);
        }
    }

    public void put(String key, String value) {
        try (Jedis jedis = pool.getResource()) {
            jedis.set(cacheKey(key), value);
        }
    }

    public void evict(String key) {
        try (Jedis jedis = pool.getResource()) {
            jedis.del(cacheKey(key));
        }
    }

    public void clear() {
        try (Jedis jedis = pool.getResource()) {
            jedis.flushDB();
        }
    }

    private static String cacheKey(String key) {
        return "item:" + key;
    }

    @Override
    public void close() {
        pool.close();
    }
}
