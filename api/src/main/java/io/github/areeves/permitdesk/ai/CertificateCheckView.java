package io.github.areeves.permitdesk.ai;

import java.util.List;

/**
 * Where an application's certificate check stands. {@code status} is NONE before a certificate is
 * uploaded, and UNREADABLE when the file has no text to read. Values and flags are only sent
 * once the status is DONE.
 */
record CertificateCheckView(
        String status, CertificateDetails details, List<CertificateFlag> flags) {

    static CertificateCheckView none() {
        return waiting("NONE");
    }

    static CertificateCheckView waiting(String status) {
        return new CertificateCheckView(status, null, List.of());
    }
}
