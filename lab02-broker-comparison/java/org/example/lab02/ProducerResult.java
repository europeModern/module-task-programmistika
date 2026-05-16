package org.example.lab02;

public record ProducerResult(
        long sent,
        long errors,
        long durationMs
) {
}
