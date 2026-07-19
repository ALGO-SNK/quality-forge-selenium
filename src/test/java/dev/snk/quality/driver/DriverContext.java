package dev.snk.quality.driver;

import org.openqa.selenium.WebDriver;

public final class DriverContext {
    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    private DriverContext() {
    }

    public static void start(String browser) {
        if (DRIVER.get() != null) {
            throw new IllegalStateException("A WebDriver is already bound to this thread");
        }
        DRIVER.set(DriverFactory.create(browser));
    }

    public static WebDriver driver() {
        WebDriver driver = DRIVER.get();
        if (driver == null) {
            throw new IllegalStateException("No WebDriver is bound to thread " + Thread.currentThread().getName());
        }
        return driver;
    }

    public static boolean hasDriver() {
        return DRIVER.get() != null;
    }

    public static void stop() {
        WebDriver driver = DRIVER.get();
        try {
            if (driver != null) {
                driver.quit();
            }
        } finally {
            DRIVER.remove();
        }
    }
}
