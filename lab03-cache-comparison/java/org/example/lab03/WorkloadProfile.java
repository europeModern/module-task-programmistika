package org.example.lab03;

public enum WorkloadProfile {
    READ_HEAVY("read-heavy", 0.8),
    BALANCED("balanced", 0.5),
    WRITE_HEAVY("write-heavy", 0.2);

    private final String label;
    private final double readRatio;

    WorkloadProfile(String label, double readRatio) {
        this.label = label;
        this.readRatio = readRatio;
    }

    public String label() {
        return label;
    }

    public double readRatio() {
        return readRatio;
    }
}
