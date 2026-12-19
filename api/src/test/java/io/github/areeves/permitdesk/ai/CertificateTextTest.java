package io.github.areeves.permitdesk.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;

class CertificateTextTest {

    @Test
    void readsTheTextLayerOfAPdf() throws IOException {
        byte[] pdf =
                CertificatePdfs.withText(
                        "Certificate of Liability Insurance",
                        "Insured: Example Events Association");

        var text = CertificateText.read(new ByteArrayResource(pdf));

        assertThat(text).hasValueSatisfying(read -> assertThat(read).contains("Example Events"));
    }

    @Test
    void aPdfWithNoTextHasNothingToRead() throws IOException {
        var text = CertificateText.read(new ByteArrayResource(CertificatePdfs.blank()));

        assertThat(text).isEmpty();
    }

    @Test
    void aFileThatIsNotAPdfHasNothingToRead() {
        var text =
                CertificateText.read(new ByteArrayResource("%PDF-1.4\nnot a real one".getBytes()));

        assertThat(text).isEmpty();
    }

    @Test
    void aFewStrayMarksAreNotACertificate() {
        assertThat(CertificateText.clean("  . \n - \n")).isEmpty();
    }

    @Test
    void longTextIsCutToTheLimit() {
        String longText = "word ".repeat(CertificateText.MAX_CHARS);

        var text = CertificateText.clean(longText);

        assertThat(text)
                .hasValueSatisfying(read -> assertThat(read).hasSize(CertificateText.MAX_CHARS));
    }

    @Test
    void onlyPdfsCanBeRead() {
        assertThat(CertificateText.isPdf("application/pdf")).isTrue();
        assertThat(CertificateText.isPdf("image/png")).isFalse();
        assertThat(CertificateText.isPdf(null)).isFalse();
    }
}
