package dev.snk.quality.test;

import dev.snk.quality.artifact.ArtifactContext;
import dev.snk.quality.artifact.TestArtifacts;
import dev.snk.quality.artifact.TraceCollector;
import dev.snk.quality.driver.DriverContext;
import dev.snk.quality.page.LoginPage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Optional;
import org.testng.annotations.Parameters;

import java.lang.reflect.Method;

import static dev.snk.quality.config.FrameworkSettings.settings;

public abstract class BaseUiTest {
    private static final Logger LOG = LoggerFactory.getLogger(BaseUiTest.class);
    protected LoginPage loginPage;

    @Parameters("browser")
    @BeforeMethod(alwaysRun = true)
    public void startBrowser(@Optional String suiteBrowser, Method method) {
        String browser = suiteBrowser == null || suiteBrowser.isBlank() ? settings().value("browser") : suiteBrowser;
        ArtifactContext.start(getClass().getSimpleName(), method.getName());
        TraceCollector.start();
        LOG.info("Starting {} on {} for {}", settings().gridRun() ? "Grid session" : "local browser", browser,
                ArtifactContext.testId());
        DriverContext.start(browser);
        loginPage = new LoginPage(DriverContext.driver()).open();
    }

    @AfterMethod(alwaysRun = true)
    public void stopBrowser(ITestResult result) {
        try {
            if (DriverContext.hasDriver()) {
                TestArtifacts.collect(result, DriverContext.driver());
            }
        } finally {
            DriverContext.stop();
            LOG.info("Finished {} with status {}", ArtifactContext.testId(), statusName(result.getStatus()));
            ArtifactContext.clear();
        }
    }

    private static String statusName(int status) {
        return switch (status) {
            case ITestResult.SUCCESS -> "PASS";
            case ITestResult.FAILURE -> "FAIL";
            case ITestResult.SKIP -> "SKIP";
            default -> "UNKNOWN";
        };
    }
}
