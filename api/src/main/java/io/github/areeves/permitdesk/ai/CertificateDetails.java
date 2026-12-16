package io.github.areeves.permitdesk.ai;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Values read from a certificate. A null field is one the provider could not find. */
public record CertificateDetails(
        Extracted<String> insuredName,
        Extracted<BigDecimal> coverageAmount,
        Extracted<LocalDate> validFrom,
        Extracted<LocalDate> validUntil) {}
