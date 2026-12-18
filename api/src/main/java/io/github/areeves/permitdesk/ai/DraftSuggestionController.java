package io.github.areeves.permitdesk.ai;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/applications/{applicationId}/draft-suggestions")
class DraftSuggestionController {

    record SuggestionRequest(@NotBlank @Size(max = 5000) String description, String timeZone) {}

    record CheckedRequest(@NotNull Long id, @NotNull List<String> fields) {}

    private final DraftSuggestionService service;

    DraftSuggestionController(DraftSuggestionService service) {
        this.service = service;
    }

    @GetMapping
    DraftSuggestionView current(Principal principal, @PathVariable long applicationId) {
        return service.current(principal.getName(), applicationId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    DraftSuggestionView request(
            Principal principal,
            @PathVariable long applicationId,
            @Valid @RequestBody SuggestionRequest body) {
        return service.request(
                principal.getName(), applicationId, body.description(), body.timeZone());
    }

    @PostMapping("/checked")
    DraftSuggestionView checked(
            Principal principal,
            @PathVariable long applicationId,
            @Valid @RequestBody CheckedRequest body) {
        return service.markChecked(principal.getName(), applicationId, body.id(), body.fields());
    }
}
