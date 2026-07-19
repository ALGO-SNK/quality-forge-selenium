package dev.snk.quality.config;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

public final class FrameworkSettings {
    private static final FrameworkSettings INSTANCE = new FrameworkSettings();
    private final Properties defaults = new Properties();

    private FrameworkSettings() {
        try (InputStream stream = FrameworkSettings.class.getResourceAsStream("/framework.properties")) {
            if (stream == null) {
                throw new IllegalStateException("framework.properties is missing from the test classpath");
            }
            defaults.load(stream);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to load framework configuration", exception);
        }
    }

    public static FrameworkSettings settings() {
        return INSTANCE;
    }

    public String value(String key) {
        String systemValue = System.getProperty(key);
        if (hasText(systemValue)) {
            return systemValue.trim();
        }
        String environmentValue = System.getenv(toEnvironmentName(key));
        if (hasText(environmentValue)) {
            return environmentValue.trim();
        }
        String defaultValue = defaults.getProperty(key);
        if (!hasText(defaultValue)) {
            throw new IllegalArgumentException("Missing required configuration: " + key);
        }
        return defaultValue.trim();
    }

    public URI baseUrl() {
        return URI.create(value("base.url"));
    }

    public URI gridUrl() {
        return URI.create(value("grid.url"));
    }

    public boolean headless() {
        return Boolean.parseBoolean(value("headless"));
    }

    public boolean gridRun() {
        return "grid".equalsIgnoreCase(value("run.mode"));
    }

    public int timeoutSeconds() {
        return positiveInt("timeout.seconds");
    }

    public int pageLoadTimeoutSeconds() {
        return positiveInt("page.load.timeout.seconds");
    }

    public int threadCount() {
        return positiveInt("threads");
    }

    public int retryCount() {
        return nonNegativeInt("retry.count");
    }

    public Path artifactsDirectory() {
        return Path.of(value("artifacts.directory"));
    }

    public boolean emailEnabled() {
        return Boolean.parseBoolean(value("email.enabled"));
    }

    private int positiveInt(String key) {
        int parsed = parseInt(key);
        if (parsed < 1) {
            throw new IllegalArgumentException(key + " must be greater than zero");
        }
        return parsed;
    }

    private int nonNegativeInt(String key) {
        int parsed = parseInt(key);
        if (parsed < 0) {
            throw new IllegalArgumentException(key + " must be zero or greater");
        }
        return parsed;
    }

    private int parseInt(String key) {
        try {
            return Integer.parseInt(value(key));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(key + " must be a number", exception);
        }
    }

    private static String toEnvironmentName(String key) {
        return key.toUpperCase(Locale.ROOT).replace('.', '_').replace('-', '_');
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
