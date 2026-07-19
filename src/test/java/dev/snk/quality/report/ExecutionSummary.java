package dev.snk.quality.report;

import java.time.Instant;
import java.util.List;

public record ExecutionSummary(
        String suiteName,
        Instant generatedAt,
        int passed,
        int failed,
        int skipped,
        List<TestOutcome> outcomes) {

    public int total() {
        return passed + failed + skipped;
    }

    public double passPercentage() {
        return total() == 0 ? 0.0 : (passed * 100.0) / total();
    }
}
