package dev.snk.quality.artifact;

import io.qameta.allure.Allure;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.logging.LogEntry;
import org.openqa.selenium.logging.LogType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestResult;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static dev.snk.quality.config.FrameworkSettings.settings;

public final class TestArtifacts {
    private static final Logger LOG = LoggerFactory.getLogger(TestArtifacts.class);

    private TestArtifacts() {
    }

    public static void collect(ITestResult result, WebDriver driver) {
        Path trace = writeTraceSafely();
        attachFile("WebDriver command trace", "text/plain", trace);
        captureBrowserLogs(driver);
        if (!result.isSuccess()) {
            captureScreenshot(driver);
            capturePageSource(driver);
        }
    }

    private static Path writeTraceSafely() {
        try {
            return TraceCollector.write();
        } catch (RuntimeException exception) {
            LOG.warn("Unable to persist WebDriver trace", exception);
            return null;
        }
    }

    private static void captureScreenshot(WebDriver driver) {
        try {
            byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            Path file = artifactPath("screenshots", ".png");
            Files.write(file, screenshot);
            Allure.addAttachment("Failure screenshot", "image/png", new ByteArrayInputStream(screenshot), ".png");
        } catch (RuntimeException | IOException exception) {
            LOG.warn("Unable to capture failure screenshot", exception);
        }
    }

    private static void capturePageSource(WebDriver driver) {
        try {
            String source = driver.getPageSource();
            Path file = artifactPath("page-source", ".html");
            Files.writeString(file, source, StandardCharsets.UTF_8);
            Allure.addAttachment("Failure page source", "text/html", source, ".html");
        } catch (RuntimeException | IOException exception) {
            LOG.warn("Unable to capture page source", exception);
        }
    }

    private static void captureBrowserLogs(WebDriver driver) {
        try {
            List<LogEntry> entries = driver.manage().logs().get(LogType.BROWSER).getAll();
            String content = entries.isEmpty()
                    ? "No browser console entries were emitted."
                    : entries.stream().map(LogEntry::toString).collect(java.util.stream.Collectors.joining(System.lineSeparator()));
            Path file = artifactPath("browser-logs", ".log");
            Files.writeString(file, content, StandardCharsets.UTF_8);
            Allure.addAttachment("Browser console", "text/plain", content, ".log");
        } catch (RuntimeException | IOException exception) {
            LOG.info("Browser console logs are unavailable for this driver: {}", exception.getMessage());
        }
    }

    private static Path artifactPath(String directory, String extension) throws IOException {
        Path folder = settings().artifactsDirectory().resolve(directory);
        Files.createDirectories(folder);
        return folder.resolve(ArtifactContext.testId() + extension);
    }

    private static void attachFile(String name, String type, Path path) {
        if (path == null || Files.notExists(path)) {
            return;
        }
        try (InputStream stream = Files.newInputStream(path)) {
            Allure.addAttachment(name, type, stream, ".log");
        } catch (IOException exception) {
            LOG.warn("Unable to attach {}", path, exception);
        }
    }
}
