package org.example.lab03;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public final class Infrastructure {

    private Infrastructure() {
    }

    public static void waitForServices() throws Exception {
        int attempts = Integer.parseInt(env("SERVICE_CONNECT_RETRIES", "30"));
        long delayMs = Long.parseLong(env("SERVICE_CONNECT_DELAY_MS", "2000"));

        Exception lastError = null;
        for (int attempt = 1; attempt <= attempts; attempt++) {
            try {
                try (Connection connection = Database.getConnection()) {
                    connection.prepareStatement("SELECT 1").execute();
                }
                try (RedisCache cache = createRedis(new Metrics())) {
                    cache.get("health-check");
                }
                return;
            } catch (Exception e) {
                lastError = e;
                if (attempt < attempts) {
                    Thread.sleep(delayMs);
                }
            }
        }
        throw lastError;
    }

    public static RedisCache createRedis(Metrics metrics) {
        return new RedisCache(env("REDIS_HOST", "localhost"), Integer.parseInt(env("REDIS_PORT", "6379")), metrics);
    }

    public static List<String> loadKeys(Connection connection) throws Exception {
        List<String> keys = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT item_key FROM items ORDER BY id LIMIT 1000");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                keys.add(rs.getString(1));
            }
        }
        return keys;
    }

    private static String env(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
