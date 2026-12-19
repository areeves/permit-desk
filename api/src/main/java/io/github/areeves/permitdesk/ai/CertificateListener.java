package io.github.areeves.permitdesk.ai;

import io.github.areeves.permitdesk.application.CertificateRemoved;
import io.github.areeves.permitdesk.application.CertificateUploaded;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Starts a check when a certificate arrives, in the same transaction as the upload. */
@Component
class CertificateListener {

    private final CertificateCheckService checks;

    CertificateListener(CertificateCheckService checks) {
        this.checks = checks;
    }

    @EventListener
    void on(CertificateUploaded event) {
        checks.request(event.applicationId(), event.contentType());
    }

    @EventListener
    void on(CertificateRemoved event) {
        checks.discardFor(event.applicationId());
    }
}
