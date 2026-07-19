package dev.snk.quality.listener;

import org.testng.IAlterSuiteListener;
import org.testng.xml.XmlSuite;

import java.util.List;

import static dev.snk.quality.config.FrameworkSettings.settings;

public final class ParallelSuiteConfigurer implements IAlterSuiteListener {
    @Override
    public void alter(List<XmlSuite> suites) {
        for (XmlSuite suite : suites) {
            suite.setThreadCount(settings().threadCount());
            suite.setDataProviderThreadCount(settings().threadCount());
        }
    }
}
