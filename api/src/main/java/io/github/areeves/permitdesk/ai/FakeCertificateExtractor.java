package io.github.areeves.permitdesk.ai;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;

/** Always reads the same certificate, whatever the text says. */
class FakeCertificateExtractor implements CertificateExtractor {

    @Override
    public AiResult<CertificateDetails> extract(String certificateText) {
        var details =
                new CertificateDetails(
                        new Extracted<>("Example Events Association", null),
                        new Extracted<>(new BigDecimal("1000000.00"), null),
                        new Extracted<>(LocalDate.of(2030, 1, 1), null),
                        new Extracted<>(LocalDate.of(2030, 12, 31), null));
        return new AiResult<>(details, new AiCall("fake", "fake-v1", Duration.ZERO, 0, 0));
    }
}
