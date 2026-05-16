package org.example.lab02;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.util.KeyValue;

public final class RedisBroker implements Broker {

    public static final String QUEUE_KEY = "benchmark:queue";

    private final JedisPool pool;

    public RedisBroker(String host, int port) {
        JedisPoolConfig config = new JedisPoolConfig();
        config.setMaxTotal(16);
        pool = new JedisPool(config, host, port, 2000);
    }

    @Override
    public void publish(byte[] message) {
        try (Jedis jedis = pool.getResource()) {
            jedis.lpush(QUEUE_KEY.getBytes(), message);
        }
    }

    @Override
    public byte[] consume(long timeoutMs) {
        try (Jedis jedis = pool.getResource()) {
            KeyValue<byte[], byte[]> result = jedis.brpop((double) timeoutMs / 1000.0, QUEUE_KEY.getBytes());
            if (result == null) {
                return null;
            }
            return result.getValue();
        }
    }

    @Override
    public void purge() {
        try (Jedis jedis = pool.getResource()) {
            jedis.del(QUEUE_KEY);
        }
    }

    @Override
    public long queueDepth() {
        try (Jedis jedis = pool.getResource()) {
            Long length = jedis.llen(QUEUE_KEY);
            return length == null ? 0 : length;
        }
    }

    @Override
    public void close() {
        pool.close();
    }
}
