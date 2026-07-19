package dev.snk.quality.artifact;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static dev.snk.quality.config.FrameworkSettings.settings;

public final class TraceCollector {
    private static final ThreadLocal<List<String>> EVENTS = ThreadLocal.withInitial(ArrayList::new);

    private TraceCollector() {
    }

    public static void start() {
        EVENTS.set(new ArrayList<>());
        record("TRACE START");
    }

    public static void record(String event) {
        EVENTS.get().add(Instant.now() + " | " + Thread.currentThread().getName() + " | " + event);
    }

    public static Path write() {
        Path target = settings().artifactsDirectory().resolve("traces")
                .resolve(ArtifactContext.testId() + ".log");
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, EVENTS.get(), StandardCharsets.UTF_8);
            return target;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write WebDriver trace", exception);
        } finally {
            EVENTS.remove();
        }
    }
}
