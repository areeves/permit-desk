package io.github.areeves.permitdesk.review;

import io.github.areeves.permitdesk.review.CoordinatorViews.CoordinatorQueueItem;
import io.github.areeves.permitdesk.review.CoordinatorViews.RoutingDetail;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
}
