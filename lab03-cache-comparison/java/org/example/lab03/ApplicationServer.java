package org.example.lab03;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public final class ApplicationServer {

    private ApplicationServer() {
    }

    public static void run() throws Exception {
        Infrastructure.waitForServices();

        CacheStrategyType strategyType = CacheStrategyType.valueOf(
                System.getenv().getOrDefault("CACHE_STRATEGY", "CACHE_ASIDE"));
        Metrics metrics = new Metrics();

        try (var connection = Database.getConnection();
             RedisCache cache = Infrastructure.createRedis(metrics)) {

            ItemRepository repository = new ItemRepository(connection, metrics);
            CacheStrategy strategy = switch (strategyType) {
                case CACHE_ASIDE -> new CacheAsideStrategy(repository, cache, metrics);
                case WRITE_THROUGH -> new WriteThroughStrategy(repository, cache, metrics);
                case WRITE_BACK -> new WriteBackStrategy(repository, cache, metrics);
            };

            HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
            server.createContext("/items/", exchange -> {
                try {
                    handleItem(strategy, exchange);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            server.createContext("/health", exchange -> write(exchange, 200, "ok"));
            server.setExecutor(null);
            server.start();

            System.out.printf("Application started: strategy=%s port=8080%n", strategyType);
            Thread.currentThread().join();
        }
    }

    private static void handleItem(CacheStrategy strategy, HttpExchange exchange) throws Exception {
        String path = exchange.getRequestURI().getPath();
        String key = path.substring("/items/".length());

        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            String value = strategy.get(key);
            if (value == null) {
                write(exchange, 404, "not found");
                return;
            }
            write(exchange, 200, value);
            return;
        }

        if ("PUT".equalsIgnoreCase(exchange.getRequestMethod())) {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            strategy.put(key, body);
            write(exchange, 204, "");
            return;
        }

        write(exchange, 405, "method not allowed");
    }

    private static void write(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
