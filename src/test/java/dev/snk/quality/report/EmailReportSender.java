package dev.snk.quality.report;

import jakarta.activation.DataHandler;
import jakarta.activation.FileDataSource;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class EmailReportSender {
    private static final Logger LOG = LoggerFactory.getLogger(EmailReportSender.class);

    private EmailReportSender() {
    }

    public static void send(ExecutionSummary summary, Path pdfReport) {
        String host = environment("SMTP_HOST");
        String username = environment("SMTP_USERNAME");
        String password = environment("SMTP_PASSWORD");
        String from = environment("EMAIL_FROM");
        String to = environment("EMAIL_TO");
        if (host.isBlank() || from.isBlank() || to.isBlank()) {
            LOG.warn("Email is enabled, but SMTP_HOST, EMAIL_FROM, or EMAIL_TO is missing; notification skipped");
            return;
        }

        Properties properties = new Properties();
        properties.put("mail.smtp.host", host);
        properties.put("mail.smtp.port", environmentOrDefault("SMTP_PORT", "587"));
        properties.put("mail.smtp.auth", Boolean.toString(!username.isBlank()));
        properties.put("mail.smtp.starttls.enable", environmentOrDefault("SMTP_STARTTLS", "true"));
        properties.put("mail.smtp.connectiontimeout", "10000");
        properties.put("mail.smtp.timeout", "10000");

        Session session = Session.getInstance(properties, new jakarta.mail.Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });

        try {
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(from));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
            message.setSubject("[Quality Forge] " + summary.failed() + " failed / " + summary.total() + " total");

            MimeBodyPart body = new MimeBodyPart();
            body.setText(body(summary));
            Multipart multipart = new MimeMultipart();
            multipart.addBodyPart(body);
            if (pdfReport != null && Files.exists(pdfReport)) {
                MimeBodyPart attachment = new MimeBodyPart();
                attachment.setDataHandler(new DataHandler(new FileDataSource(pdfReport.toFile())));
                attachment.setFileName(pdfReport.getFileName().toString());
                multipart.addBodyPart(attachment);
            }
            message.setContent(multipart);
            Transport.send(message);
            LOG.info("Execution summary email sent to configured recipients");
        } catch (MessagingException exception) {
            LOG.error("Unable to send execution summary email", exception);
        }
    }

    private static String body(ExecutionSummary summary) {
        String runUrl = runUrl();
        return "Quality Forge execution completed.\n\n"
                + "Suite: " + summary.suiteName() + "\n"
                + "Total: " + summary.total() + "\n"
                + "Passed: " + summary.passed() + "\n"
                + "Failed: " + summary.failed() + "\n"
                + "Skipped: " + summary.skipped() + "\n"
                + String.format("Pass rate: %.1f%%\n", summary.passPercentage())
                + (runUrl.isBlank() ? "" : "CI run: " + runUrl + "\n")
                + "\nSee the attached PDF and CI artifacts for Allure, JUnit XML, logs, screenshots, traces, and videos.";
    }

    private static String runUrl() {
        String server = environment("GITHUB_SERVER_URL");
        String repository = environment("GITHUB_REPOSITORY");
        String runId = environment("GITHUB_RUN_ID");
        return server.isBlank() || repository.isBlank() || runId.isBlank()
                ? ""
                : server + "/" + repository + "/actions/runs/" + runId;
    }

    private static String environment(String name) {
        return System.getenv(name) == null ? "" : System.getenv(name).trim();
    }

    private static String environmentOrDefault(String name, String fallback) {
        String value = environment(name);
        return value.isBlank() ? fallback : value;
    }
}
