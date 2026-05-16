package org.example.lab03;

public interface CacheStrategy {

    String get(String key) throws Exception;

    void put(String key, String value) throws Exception;

    void prepareForTest() throws Exception;

    void afterTest() throws Exception;

    Metrics metrics();

    CacheStrategyType type();
}
