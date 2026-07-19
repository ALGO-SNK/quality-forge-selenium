package dev.snk.quality.listener;

import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;

import static dev.snk.quality.config.FrameworkSettings.settings;

public final class ConfigurableRetry implements IRetryAnalyzer {
    private final ConcurrentMap<String, AtomicInteger> attempts = new ConcurrentHashMap<>();

    @Override
    public boolean retry(ITestResult result) {
        String key = result.getMethod().getQualifiedName() + "#" + java.util.Arrays.deepHashCode(result.getParameters());
        int currentAttempt = attempts.computeIfAbsent(key, ignored -> new AtomicInteger()).getAndIncrement();
        return currentAttempt < settings().retryCount();
    }
}
