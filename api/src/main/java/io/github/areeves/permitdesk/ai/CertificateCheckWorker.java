package io.github.areeves.permitdesk.ai;

import io.github.areeves.permitdesk.application.AttachmentService;
import io.github.areeves.permitdesk.application.AttachmentService.Download;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Runs waiting checks one at a time. The model call happens outside any transaction, and a check
 * that was interrupted by a restart is still pending, so it runs again.
 */
@Component
class CertificateCheckWorker {

    private static final Logger log = LoggerFactory.getLogger(CertificateCheckWorker.class);

    private final CertificateCheckService service;
    private final AttachmentService attachments;
    private final CertificateExtractor extractor;

    CertificateCheckWorker(
            CertificateCheckService service,
            AttachmentService attachments,
            CertificateExtractor extractor) {
        this.service = service;
        this.attachments = attachments;
        this.extractor = extractor;
    }

    @Scheduled(fixedDelayString = "${app.ai.jobs.poll-delay:1s}")
    void runNext() {
        service.nextPending().ifPresent(this::run);
    }

    private void run(CertificateCheckJob job) {
        try {
            check(job);
        } catch (RuntimeException e) {
            // Only the type: a message could repeat what the certificate says.
            log.warn("Certificate check {} failed: {}", job.getId(), e.getClass().getSimpleName());
            service.fail(job.getId());
        }
    }

    private void check(CertificateCheckJob job) {
        Optional<Download> certificate =
                attachments.certificateForBackgroundWork(job.getApplicationId());
        if (certificate.isEmpty()) {
            service.discard(job.getId());
            return;
        }
        Optional<String> text = CertificateText.read(certificate.get().file());
        if (text.isEmpty()) {
            service.unreadable(job.getId());
            return;
        }
        service.complete(job.getId(), text.get(), extractor.extract(text.get()));
    }
}
