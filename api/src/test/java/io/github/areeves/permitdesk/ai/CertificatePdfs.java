package io.github.areeves.permitdesk.ai;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

/** Builds small PDFs for tests, so none of them needs a real certificate. */
final class CertificatePdfs {

    private CertificatePdfs() {}

    /** A one-page PDF with a line of text for each argument. Plain ASCII only. */
    static byte[] withText(String... lines) throws IOException {
        try (PDDocument pdf = new PDDocument()) {
            PDPage page = new PDPage();
            pdf.addPage(page);
            try (PDPageContentStream out = new PDPageContentStream(pdf, page)) {
                writeLines(out, lines);
            }
            return bytesOf(pdf);
        }
    }

    /** A one-page PDF with nothing on it, like a scan whose text was never read. */
    static byte[] blank() throws IOException {
        try (PDDocument pdf = new PDDocument()) {
            pdf.addPage(new PDPage());
            return bytesOf(pdf);
        }
    }

    private static void writeLines(PDPageContentStream out, String[] lines) throws IOException {
        out.beginText();
        out.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
        out.setLeading(14);
        out.newLineAtOffset(50, 700);
        for (String line : lines) {
            out.showText(line);
            out.newLine();
        }
        out.endText();
    }

    private static byte[] bytesOf(PDDocument pdf) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        pdf.save(bytes);
        return bytes.toByteArray();
    }
}
