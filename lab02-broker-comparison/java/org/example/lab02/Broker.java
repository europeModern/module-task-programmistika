package org.example.lab02;

public interface Broker extends AutoCloseable {

    void publish(byte[] message) throws Exception;

    byte[] consume(long timeoutMs) throws Exception;

    void purge() throws Exception;

    long queueDepth() throws Exception;
}
