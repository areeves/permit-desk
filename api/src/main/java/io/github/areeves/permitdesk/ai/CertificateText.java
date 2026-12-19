package io.github.areeves.permitdesk.ai;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.core.io.Resource;

/** Reads the text layer of a PDF. Scans and photos have none, so they come back empty. */
final class CertificateText {

    static final String PDF = "application/pdf";
    static final int MAX_PAGES = 10;
    static final int MAX_CHARS = 20_000;

    /** Fewer letters than this is a stray mark, not a certificate. */
    static final int MIN_NON_BLANK_CHARS = 20;

    private CertificateText() {}

    static boolean isPdf(String contentType) {
        return PDF.equals(contentType);
    }

    /** The text, or empty if the file cannot be opened or holds no text. */
    static Optional<String> read(Resource file) {
        try (InputStream in = file.getInputStream();
                PDDocument pdf = Loader.loadPDF(in.readAllBytes())) {
            return clean(extract(pdf));
        } catch (IOException | RuntimeException e) {
            // A damaged or locked file is a file nobody can read, not a failure of ours.
            return Optional.empty();
        }
    }

    private static String extract(PDDocument pdf) throws IOException {
        PDFTextStripper stripper = new PDFTextStripper();
        stripper.setEndPage(MAX_PAGES);
        return stripper.getText(pdf);
    }

    static Optional<String> clean(String text) {
        String stripped = text.strip();
        long visible = stripped.codePoints().filter(c -> !Character.isWhitespace(c)).count();
        if (visible < MIN_NON_BLANK_CHARS) {
            return Optional.empty();
        }
        boolean tooLong = stripped.length() > MAX_CHARS;
        return Optional.of(tooLong ? stripped.substring(0, MAX_CHARS) : stripped);
    }
}
