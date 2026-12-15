package io.github.areeves.permitdesk.review;

import io.github.areeves.permitdesk.review.CoordinatorViews.QueueItem;
import io.github.areeves.permitdesk.review.ReviewerViews.ReviewDetail;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reviewer/applications")
class ReviewerController {

    private final ReviewerService service;

    ReviewerController(ReviewerService service) {
        this.service = service;
    }

    /** Applications waiting for the reviewer's department, soonest event first. */
    @GetMapping
    List<QueueItem> queue(Principal principal) {
        return service.queue(principal.getName());
    }

    @GetMapping("/{id}")
    ReviewDetail detail(Principal principal, @PathVariable long id) {
        return service.detail(principal.getName(), id);
    }

    @GetMapping("/{id}/attachments/{attachmentId}/content")
    ResponseEntity<Resource> download(
            Principal principal, @PathVariable long id, @PathVariable long attachmentId) {
        return service.download(principal.getName(), id, attachmentId).toResponse();
    }

    @PostMapping("/{id}/decision")
    ReviewDetail decide(
            Principal principal,
            @PathVariable long id,
            @Valid @RequestBody DecisionRequest request) {
        return service.decide(principal.getName(), id, request);
    }
}
