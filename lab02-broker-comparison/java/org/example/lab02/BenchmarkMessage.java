package org.example.lab02;

import java.nio.ByteBuffer;
import java.util.Arrays;

public final class BenchmarkMessage {

    private final long id;
    private final long sentAtNanos;
    private final byte[] payload;

    public BenchmarkMessage(long id, long sentAtNanos, byte[] payload) {
        this.id = id;
        this.sentAtNanos = sentAtNanos;
        this.payload = payload;
    }

    public long id() {
        return id;
    }

    public long sentAtNanos() {
        return sentAtNanos;
    }

    public byte[] payload() {
        return payload;
    }

    public static byte[] createPayload(int messageSizeBytes) {
        byte[] payload = new byte[Math.max(0, messageSizeBytes - 24)];
        Arrays.fill(payload, (byte) 'x');
        return payload;
    }

    public byte[] serialize() {
        ByteBuffer buffer = ByteBuffer.allocate(20 + payload.length);
        buffer.putLong(id);
        buffer.putLong(sentAtNanos);
        buffer.putInt(payload.length);
        buffer.put(payload);
        return buffer.array();
    }

    public static BenchmarkMessage deserialize(byte[] data) {
        ByteBuffer buffer = ByteBuffer.wrap(data);
        long id = buffer.getLong();
        long sentAtNanos = buffer.getLong();
        int payloadLength = buffer.getInt();
        byte[] payload = new byte[payloadLength];
        buffer.get(payload);
        return new BenchmarkMessage(id, sentAtNanos, payload);
    }

    @Override
    public String toString() {
        return "BenchmarkMessage{id=" + id + ", sentAtNanos=" + sentAtNanos
                + ", payloadSize=" + payload.length + "}";
    }
}
