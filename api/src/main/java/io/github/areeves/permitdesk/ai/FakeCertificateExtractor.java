package io.github.areeves.permitdesk.ai;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;

/**
 * Always reads the same certificate, whatever the text says. It insures the organizer in the demo
 * recorder (`demo/src/people.ts`) and covers any date it books, so the recorded check has nothing
 * to flag.
 */
class FakeCertificateExtractor implements CertificateExtractor {

    @Override
    public AiResult<CertificateDetails> extract(String certificateText) {
        var details =
                new CertificateDetails(
                        new Extracted<>("Harvest Fair Committee", null),
                        new Extracted<>(new BigDecimal("1000000.00"), null),
                        new Extracted<>(LocalDate.of(2020, 1, 1), null),
                        new Extracted<>(LocalDate.of(2099, 12, 31), null));
        return new AiResult<>(details, new AiCall("fake", "fake-v1", Duration.ZERO, 0, 0));
    }
}
