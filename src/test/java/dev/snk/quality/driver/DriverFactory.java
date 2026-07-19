package dev.snk.quality.driver;

import dev.snk.quality.artifact.ArtifactContext;
import org.openqa.selenium.MutableCapabilities;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.support.events.EventFiringDecorator;

import java.net.MalformedURLException;
import java.time.Duration;

import static dev.snk.quality.config.FrameworkSettings.settings;

public final class DriverFactory {
    private DriverFactory() {
    }

    public static WebDriver create(String requestedBrowser) {
        Browser browser = Browser.from(requestedBrowser);
        MutableCapabilities options = optionsFor(browser);
        if (settings().gridRun()) {
            options.setCapability("se:name", ArtifactContext.testId());
            options.setCapability("se:recordVideo", true);
        }

        WebDriver original = settings().gridRun()
                ? remoteDriver(options)
                : localDriver(browser, options);
        original.manage().timeouts().implicitlyWait(Duration.ZERO);
        original.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(settings().pageLoadTimeoutSeconds()));
        return new EventFiringDecorator<>(new CommandTraceListener()).decorate(original);
    }

    private static WebDriver remoteDriver(MutableCapabilities options) {
        try {
            return new RemoteWebDriver(settings().gridUrl().toURL(), options);
        } catch (MalformedURLException exception) {
            throw new IllegalArgumentException("Invalid Grid URL: " + settings().gridUrl(), exception);
        }
    }

    private static WebDriver localDriver(Browser browser, MutableCapabilities options) {
        return switch (browser) {
            case CHROME -> new ChromeDriver((ChromeOptions) options);
            case FIREFOX -> new FirefoxDriver((FirefoxOptions) options);
            case EDGE -> new EdgeDriver((EdgeOptions) options);
        };
    }

    private static MutableCapabilities optionsFor(Browser browser) {
        return switch (browser) {
            case CHROME -> chromeOptions();
            case FIREFOX -> firefoxOptions();
            case EDGE -> edgeOptions();
        };
    }

    private static ChromeOptions chromeOptions() {
        ChromeOptions options = new ChromeOptions();
        options.setAcceptInsecureCerts(true);
        options.addArguments("--window-size=1920,1080", "--disable-dev-shm-usage", "--no-sandbox");
        if (settings().headless()) {
            options.addArguments("--headless=new");
        }
        options.setCapability("goog:loggingPrefs", java.util.Map.of("browser", "ALL"));
        return options;
    }

    private static FirefoxOptions firefoxOptions() {
        FirefoxOptions options = new FirefoxOptions();
        options.setAcceptInsecureCerts(true);
        if (settings().headless()) {
            options.addArguments("-headless");
        }
        return options;
    }

    private static EdgeOptions edgeOptions() {
        EdgeOptions options = new EdgeOptions();
        options.setAcceptInsecureCerts(true);
        options.addArguments("--window-size=1920,1080", "--disable-dev-shm-usage", "--no-sandbox");
        if (settings().headless()) {
            options.addArguments("--headless=new");
        }
        return options;
    }
}
