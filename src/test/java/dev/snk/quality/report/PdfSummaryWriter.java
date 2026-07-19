package dev.snk.quality.report;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.awt.Color;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class PdfSummaryWriter {
    private static final PDType1Font TITLE = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private static final PDType1Font BODY = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font BODY_BOLD = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    private PdfSummaryWriter() {
    }

    public static Path write(ExecutionSummary summary, Path destination) {
        try {
            Files.createDirectories(destination.getParent());
            try (PDDocument document = new PDDocument()) {
                PDPage page = new PDPage(PDRectangle.A4);
                document.addPage(page);
                try (PDPageContentStream canvas = new PDPageContentStream(document, page)) {
                    drawHeader(canvas, summary);
                    drawResults(canvas, summary);
                }
                document.save(destination.toFile());
            }
            return destination;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to generate PDF execution report", exception);
        }
    }

    private static void drawHeader(PDPageContentStream canvas, ExecutionSummary summary) throws IOException {
        canvas.setNonStrokingColor(new Color(17, 47, 79));
        canvas.addRect(0, 760, PDRectangle.A4.getWidth(), 82);
        canvas.fill();
        text(canvas, TITLE, 20, Color.WHITE, 48, 802, "QUALITY FORGE | UI AUTOMATION");
        text(canvas, BODY, 10, new Color(220, 232, 242), 48, 781, clean(summary.suiteName()));

        String generated = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss z")
                .withZone(ZoneId.systemDefault()).format(summary.generatedAt());
        text(canvas, BODY, 10, Color.DARK_GRAY, 48, 738, "Generated: " + generated);
        text(canvas, BODY_BOLD, 13, new Color(26, 127, 75), 48, 708, "PASSED  " + summary.passed());
        text(canvas, BODY_BOLD, 13, new Color(185, 45, 45), 168, 708, "FAILED  " + summary.failed());
        text(canvas, BODY_BOLD, 13, new Color(145, 102, 15), 288, 708, "SKIPPED  " + summary.skipped());
        text(canvas, BODY_BOLD, 13, new Color(17, 47, 79), 420, 708,
                String.format("PASS  %.1f%%", summary.passPercentage()));
        canvas.setStrokingColor(new Color(200, 207, 214));
        canvas.moveTo(48, 690);
        canvas.lineTo(547, 690);
        canvas.stroke();
    }

    private static void drawResults(PDPageContentStream canvas, ExecutionSummary summary) throws IOException {
        text(canvas, BODY_BOLD, 12, new Color(17, 47, 79), 48, 665, "TEST RESULTS");
        float y = 643;
        int displayed = 0;
        for (TestOutcome outcome : summary.outcomes()) {
            if (displayed == 29) {
                text(canvas, BODY, 9, Color.DARK_GRAY, 48, y,
                        "Additional results are available in target/reports/junit and Allure.");
                break;
            }
            Color statusColor = switch (outcome.status()) {
                case "PASS" -> new Color(26, 127, 75);
                case "FAIL" -> new Color(185, 45, 45);
                default -> new Color(145, 102, 15);
            };
            text(canvas, BODY_BOLD, 9, statusColor, 48, y, outcome.status());
            text(canvas, BODY, 9, Color.BLACK, 99, y, truncate(clean(outcome.name()), 70));
            text(canvas, BODY, 9, Color.DARK_GRAY, 475, y, outcome.durationMillis() + " ms");
            y -= 18;
            displayed++;
        }
    }

    private static void text(PDPageContentStream canvas, PDType1Font font, float size, Color color,
                             float x, float y, String value) throws IOException {
        canvas.beginText();
        canvas.setFont(font, size);
        canvas.setNonStrokingColor(color);
        canvas.newLineAtOffset(x, y);
        canvas.showText(clean(value));
        canvas.endText();
    }

    private static String clean(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("[^\\x20-\\x7E]", "?");
    }

    private static String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength - 3) + "...";
    }
}
