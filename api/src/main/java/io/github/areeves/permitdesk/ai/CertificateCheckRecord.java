package io.github.areeves.permitdesk.ai;

import java.time.Instant;

/**
 * One check of a certificate, as a coordinator sees it in the history. {@code sourceText} is the
 * text read from the PDF and given to the model, and {@code details} is what the model read from it.
 * {@code retiredAt} is when a newer certificate replaced this one or the certificate was removed,
 * and is empty for the current check. There are no flags here: they are worked out against the
 * application as it is now, so they belong to the current check only.
 */
record CertificateCheckRecord(
        long id,
        String status,
        Instant requestedAt,
        Instant retiredAt,
        String sourceText,
        CertificateDetails details,
        AiCallRecord call) {}
