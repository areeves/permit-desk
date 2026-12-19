package io.github.areeves.permitdesk.ai;

import io.github.areeves.permitdesk.ai.CertificateCheckJob.Status;
import io.github.areeves.permitdesk.application.ApplicationService;
import io.github.areeves.permitdesk.application.ApplicationView;
import io.github.areeves.permitdesk.common.CityProperties;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Checks of certificates of insurance. The model's values are stored as read; flags are compared
 * again each time they are shown, so fixing the application clears them.
 */
@Service
class CertificateCheckService {

    private final CertificateCheckRepository jobs;
    private final ApplicationService applications;
    private final CityProperties city;
    private final JsonMapper json;
    private final Clock clock;

    CertificateCheckService(
            CertificateCheckRepository jobs,
            ApplicationService applications,
            CityProperties city,
            JsonMapper json,
            Clock clock) {
        this.jobs = jobs;
        this.applications = applications;
        this.city = city;
        this.json = json;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    CertificateCheckView forApplicant(String email, long applicationId) {
        return view(applications.findOwned(email, applicationId));
    }

    @Transactional(readOnly = true)
    CertificateCheckView forCoordinator(long applicationId) {
        return view(applications.findForStaff(applicationId));
    }

    /** Puts a check that failed back in the queue. */
    @Transactional
    CertificateCheckView retry(String email, long applicationId) {
        ApplicationView application = applications.findOwned(email, applicationId);
        CertificateCheckJob job =
                jobs.findByApplicationId(applicationId)
                        .orElseThrow(() -> conflict("There is no check to repeat."));
        if (job.getStatus() != Status.FAILED) {
            throw conflict("Only a check that failed can be repeated.");
        }
        job.retry();
        return view(application);
    }

    /** A new certificate replaces the old one's check, so its late result cannot land on it. */
    @Transactional
    void request(long applicationId, String contentType) {
        jobs.findByApplicationId(applicationId).ifPresent(jobs::delete);
        jobs.flush();
        Status status = CertificateText.isPdf(contentType) ? Status.PENDING : Status.UNREADABLE;
        jobs.save(new CertificateCheckJob(applicationId, status, clock.instant()));
    }

    @Transactional
    void discardFor(long applicationId) {
        jobs.findByApplicationId(applicationId).ifPresent(jobs::delete);
    }

    /** The oldest check waiting to run. */
    @Transactional(readOnly = true)
    Optional<CertificateCheckJob> nextPending() {
        return jobs.findFirstByStatusOrderByIdAsc(Status.PENDING);
    }

    @Transactional
    void complete(long jobId, AiResult<CertificateDetails> result) {
        String details = json.writeValueAsString(result.value());
        jobs.findForUpdate(jobId).ifPresent(job -> job.succeed(details, result.call()));
    }

    @Transactional
    void unreadable(long jobId) {
        jobs.findForUpdate(jobId).ifPresent(CertificateCheckJob::markUnreadable);
    }

    @Transactional
    void fail(long jobId) {
        jobs.findForUpdate(jobId).ifPresent(CertificateCheckJob::fail);
    }

    @Transactional
    void discard(long jobId) {
        jobs.findForUpdate(jobId).ifPresent(jobs::delete);
    }

    private CertificateCheckView view(ApplicationView application) {
        return jobs.findByApplicationId(application.id())
                .map(job -> viewOf(job, application))
                .orElseGet(CertificateCheckView::none);
    }

    private CertificateCheckView viewOf(CertificateCheckJob job, ApplicationView application) {
        if (job.getStatus() != Status.DONE) {
            return CertificateCheckView.waiting(job.getStatus().name());
        }
        CertificateDetails details = json.readValue(job.getDetails(), CertificateDetails.class);
        List<CertificateFlag> flags =
                CertificateRules.flags(
                        details,
                        application.organizerName(),
                        application.teardownEnd(),
                        city.timeZone());
        return new CertificateCheckView(Status.DONE.name(), details, flags);
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
