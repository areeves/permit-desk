package io.github.areeves.permitdesk.ai;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * The stored history of suggestions and certificate checks. Only coordinators read it, through the
 * coordinator prefix. Applicants see their current suggestions and check, and reviewers see none.
 */
@RestController
class AiHistoryController {

    private final DraftSuggestionService drafts;
    private final CertificateCheckService certificates;

    AiHistoryController(DraftSuggestionService drafts, CertificateCheckService certificates) {
        this.drafts = drafts;
        this.certificates = certificates;
    }

    @GetMapping("/api/v1/coordinator/applications/{applicationId}/ai-history")
    AiHistoryView history(@PathVariable long applicationId) {
        return new AiHistoryView(
                drafts.history(applicationId), certificates.history(applicationId));
    }
}
