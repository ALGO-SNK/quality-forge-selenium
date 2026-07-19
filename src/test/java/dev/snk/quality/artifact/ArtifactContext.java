package dev.snk.quality.artifact;

import java.time.Instant;
import java.util.Locale;

public final class ArtifactContext {
    private static final ThreadLocal<String> TEST_ID = ThreadLocal.withInitial(() -> "unbound-test");

    private ArtifactContext() {
    }

    public static void start(String className, String methodName) {
        String raw = className + "-" + methodName + "-" + Instant.now().toEpochMilli();
        TEST_ID.set(safeName(raw));
    }

    public static String testId() {
        return TEST_ID.get();
    }

    public static void clear() {
        TEST_ID.remove();
    }

    public static String safeName(String raw) {
        return raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]+", "-");
    }
}
