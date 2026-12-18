package io.github.areeves.permitdesk.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Runs waiting jobs one at a time. The model call happens outside any transaction, and a job that
 * was interrupted by a restart is still pending, so it runs again.
 */
@Component
class DraftSuggestionWorker {

    private static final Logger log = LoggerFactory.getLogger(DraftSuggestionWorker.class);

    private final DraftSuggestionService service;
    private final DraftExtractor extractor;

    DraftSuggestionWorker(DraftSuggestionService service, DraftExtractor extractor) {
        this.service = service;
        this.extractor = extractor;
    }

    @Scheduled(fixedDelayString = "${app.ai.jobs.poll-delay:1s}")
    void runNext() {
        service.nextPending().ifPresent(this::run);
    }

    private void run(DraftSuggestionJob job) {
        try {
            var result = extractor.extract(job.getDescription(), job.getZone());
            service.complete(job.getId(), job.getApplicationId(), result);
        } catch (RuntimeException e) {
            // Only the type: a message could repeat what the applicant wrote.
            log.warn("Draft suggestion {} failed: {}", job.getId(), e.getClass().getSimpleName());
            service.fail(job.getId());
        }
    }
}
