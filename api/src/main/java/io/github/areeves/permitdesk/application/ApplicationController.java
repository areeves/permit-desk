package io.github.areeves.permitdesk.application;

import jakarta.validation.Valid;
import java.net.URI;
import java.security.Principal;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/applications")
class ApplicationController {

    private final ApplicationService service;

    ApplicationController(ApplicationService service) {
        this.service = service;
    }

    @GetMapping
    List<ApplicationSummary> list(Principal principal) {
        return service.list(principal.getName());
    }

    @PostMapping
    ResponseEntity<ApplicationView> create(
            Principal principal, @Valid @RequestBody ApplicationForm form) {
        ApplicationView created = service.create(principal.getName(), form);
        return ResponseEntity.created(URI.create("/api/v1/applications/" + created.id()))
                .body(created);
    }

    @GetMapping("/{id}")
    ApplicationView get(Principal principal, @PathVariable long id) {
        return service.get(principal.getName(), id);
    }

    @PutMapping("/{id}")
    ApplicationView update(
            Principal principal, @PathVariable long id, @Valid @RequestBody ApplicationForm form) {
        return service.update(principal.getName(), id, form);
    }

    @PostMapping("/{id}/submit")
    ApplicationView submit(Principal principal, @PathVariable long id) {
        return service.submit(principal.getName(), id);
    }

    @PostMapping("/{id}/withdraw")
    ApplicationView withdraw(Principal principal, @PathVariable long id) {
        return service.withdraw(principal.getName(), id);
    }

    @GetMapping("/{id}/history")
    List<HistoryView> history(Principal principal, @PathVariable long id) {
        return service.history(principal.getName(), id);
    }
}
