package dev.snk.quality.driver;

import dev.snk.quality.artifact.TraceCollector;
import org.openqa.selenium.support.events.WebDriverListener;

import java.lang.reflect.Method;
import java.util.Arrays;

public final class CommandTraceListener implements WebDriverListener {
    @Override
    public void beforeAnyCall(Object target, Method method, Object[] args) {
        String arguments = args == null ? "" : Arrays.toString(args);
        TraceCollector.record("BEFORE " + method.getName() + " " + redact(arguments));
    }

    @Override
    public void afterAnyCall(Object target, Method method, Object[] args, Object result) {
        TraceCollector.record("AFTER " + method.getName());
    }

    @Override
    public void onError(Object target, Method method, Object[] args, java.lang.reflect.InvocationTargetException error) {
        Throwable cause = error.getCause() == null ? error : error.getCause();
        TraceCollector.record("ERROR " + method.getName() + " | " + cause.getClass().getSimpleName()
                + ": " + cause.getMessage());
    }

    private static String redact(String text) {
        if (text.toLowerCase().contains("password")) {
            return "[redacted]";
        }
        return text.length() > 500 ? text.substring(0, 500) + "..." : text;
    }
}
