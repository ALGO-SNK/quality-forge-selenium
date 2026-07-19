package dev.snk.quality.report;

public record TestOutcome(String name, String status, long durationMillis, String detail) {
}
