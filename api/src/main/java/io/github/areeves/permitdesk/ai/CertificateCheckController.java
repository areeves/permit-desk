package io.github.areeves.permitdesk.ai;

import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Applicants and coordinators see the check. Reviewers do not, so they have no route. */
@RestController
class CertificateCheckController {

    private final CertificateCheckService service;

    CertificateCheckController(CertificateCheckService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/applications/{applicationId}/certificate-check")
    CertificateCheckView current(Principal principal, @PathVariable long applicationId) {
        return service.forApplicant(principal.getName(), applicationId);
    }

    /** Runs a check again after it failed. */
    @PostMapping("/api/v1/applications/{applicationId}/certificate-check")
    @ResponseStatus(HttpStatus.ACCEPTED)
    CertificateCheckView retry(Principal principal, @PathVariable long applicationId) {
        return service.retry(principal.getName(), applicationId);
    }

    @GetMapping("/api/v1/coordinator/applications/{applicationId}/certificate-check")
    CertificateCheckView forCoordinator(@PathVariable long applicationId) {
        return service.forCoordinator(applicationId);
    }
}
