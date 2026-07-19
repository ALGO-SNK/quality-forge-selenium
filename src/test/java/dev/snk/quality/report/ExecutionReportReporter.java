package dev.snk.quality.report;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.IReporter;
import org.testng.ISuite;
import org.testng.ISuiteResult;
import org.testng.ITestContext;
import org.testng.ITestResult;
import org.testng.xml.XmlSuite;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static dev.snk.quality.config.FrameworkSettings.settings;

public final class ExecutionReportReporter implements IReporter {
    private static final Logger LOG = LoggerFactory.getLogger(ExecutionReportReporter.class);

    @Override
    public void generateReport(List<XmlSuite> xmlSuites, List<ISuite> suites, String outputDirectory) {
        List<TestOutcome> outcomes = new ArrayList<>();
        int passed = 0;
        int failed = 0;
        int skipped = 0;

        for (ISuite suite : suites) {
            for (ISuiteResult suiteResult : suite.getResults().values()) {
                ITestContext context = suiteResult.getTestContext();
                passed += context.getPassedTests().size();
                failed += context.getFailedTests().size();
                skipped += context.getSkippedTests().size();
                outcomes.addAll(toOutcomes(context.getPassedTests().getAllResults(), "PASS"));
                outcomes.addAll(toOutcomes(context.getFailedTests().getAllResults(), "FAIL"));
                outcomes.addAll(toOutcomes(context.getSkippedTests().getAllResults(), "SKIP"));
            }
        }
        outcomes.sort(Comparator.comparing(TestOutcome::name));
        String suiteName = suites.isEmpty() ? "UI Automation" : suites.get(0).getName();
        ExecutionSummary summary = new ExecutionSummary(suiteName, Instant.now(), passed, failed, skipped,
                List.copyOf(outcomes));
        Path pdf = PdfSummaryWriter.write(summary, Path.of("target", "reports", "execution-summary.pdf"));
        LOG.info("PDF execution report generated at {}", pdf.toAbsolutePath());
        if (settings().emailEnabled()) {
            EmailReportSender.send(summary, pdf);
        }
    }

    private static List<TestOutcome> toOutcomes(Iterable<ITestResult> results, String status) {
        List<TestOutcome> outcomes = new ArrayList<>();
        for (ITestResult result : results) {
            long duration = Math.max(0, result.getEndMillis() - result.getStartMillis());
            String parameter = result.getParameters().length == 0 ? "" : " | " + result.getParameters()[0];
            String detail = result.getThrowable() == null ? "" : result.getThrowable().toString();
            outcomes.add(new TestOutcome(result.getMethod().getQualifiedName() + parameter, status, duration, detail));
        }
        return outcomes;
    }
}
