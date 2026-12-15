package io.github.areeves.permitdesk.review;

import io.github.areeves.permitdesk.application.HistoryView;
import io.github.areeves.permitdesk.review.CoordinatorViews.CoordinatorQueueItem;
import io.github.areeves.permitdesk.review.CoordinatorViews.RoutingDetail;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/coordinator/applications")
class CoordinatorController {

    private final CoordinatorService service;

    CoordinatorController(CoordinatorService service) {
        this.service = service;
    }

    /** Applications waiting to be routed, soonest event first. */
    @GetMapping
    List<CoordinatorQueueItem> queue() {
        return service.queue();
    }

    /** Approved applications waiting for a permit, soonest event first. */
    @GetMapping("/approved")
    List<CoordinatorQueueItem> approved() {
        return service.awaitingPermit();
    }

    @GetMapping("/{id}")
    RoutingDetail detail(@PathVariable long id) {
        return service.detail(id);
    }

    @PutMapping("/{id}/routing")
    RoutingDetail route(
            Principal principal,
            @PathVariable long id,
            @Valid @RequestBody RoutingRequest request) {
        return service.confirmRouting(principal.getName(), id, request.departments());
    }

    @PostMapping("/{id}/permit")
    RoutingDetail issuePermit(Principal principal, @PathVariable long id) {
        return service.issuePermit(principal.getName(), id);
    }

    @GetMapping("/{id}/history")
    List<HistoryView> history(@PathVariable long id) {
        return service.history(id);
    }
}
