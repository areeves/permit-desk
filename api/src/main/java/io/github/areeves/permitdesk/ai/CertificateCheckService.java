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
 * again each time they are shown, so fixing the application clears them. Every check is kept. The
 * one that is not retired is the current one.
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

    /** Every check for the application, newest first, for a coordinator. */
    @Transactional(readOnly = true)
    List<CertificateCheckRecord> history(long applicationId) {
        applications.findForStaff(applicationId);
        return jobs.findByApplicationIdOrderByIdDesc(applicationId).stream()
                .map(this::recordOf)
                .toList();
    }

    /** Puts a check that failed back in the queue. */
    @Transactional
    CertificateCheckView retry(String email, long applicationId) {
        ApplicationView application = applications.findOwned(email, applicationId);
        CertificateCheckJob job =
                jobs.findByApplicationIdAndRetiredAtIsNull(applicationId)
                        .orElseThrow(() -> conflict("There is no check to repeat."));
        if (job.getStatus() != Status.FAILED) {
            throw conflict("Only a check that failed can be repeated.");
        }
        job.retry();
        return view(application);
    }

    /**
     * A new certificate retires the old one's check, so its late result cannot land on the new
     * certificate. The old check stays as history.
     */
    @Transactional
    void request(long applicationId, String contentType) {
        retireCurrent(applicationId);
        Status status = CertificateText.isPdf(contentType) ? Status.PENDING : Status.UNREADABLE;
        jobs.save(new CertificateCheckJob(applicationId, status, clock.instant()));
    }

    /** The certificate was removed, so there is nothing left to check. */
    @Transactional
    void retireFor(long applicationId) {
        retireCurrent(applicationId);
    }

    /** The oldest check waiting to run. */
    @Transactional(readOnly = true)
    Optional<CertificateCheckJob> nextPending() {
        return jobs.findFirstByStatusAndRetiredAtIsNullOrderByIdAsc(Status.PENDING);
    }

    @Transactional
    void complete(long jobId, String sourceText, AiResult<CertificateDetails> result) {
        String details = json.writeValueAsString(result.value());
        Optional<CertificateCheckJob> job = jobs.findForUpdate(jobId);
        job.ifPresent(found -> found.succeed(details, sourceText, result.call()));
    }

    @Transactional
    void unreadable(long jobId) {
        jobs.findForUpdate(jobId).ifPresent(CertificateCheckJob::markUnreadable);
    }

    @Transactional
    void fail(long jobId) {
        jobs.findForUpdate(jobId).ifPresent(CertificateCheckJob::fail);
    }

    /** Drops a check that has nothing to check. It never ran, so there is nothing to keep. */
    @Transactional
    void discard(long jobId) {
        jobs.findForUpdate(jobId).ifPresent(jobs::delete);
    }

    /**
     * A check that has not run yet is dropped: it has nothing to keep, and a worker that is already
     * reading it then finds nothing to write to. Any other check is retired and stays as history.
     * The change is flushed so that it reaches the database before a new check is inserted.
     */
    private void retireCurrent(long applicationId) {
        jobs.findByApplicationIdAndRetiredAtIsNull(applicationId).ifPresent(this::retire);
        jobs.flush();
    }

    private void retire(CertificateCheckJob job) {
        if (job.getStatus() == Status.PENDING) {
            jobs.delete(job);
            return;
        }
        job.retire(clock.instant());
    }

    private CertificateCheckView view(ApplicationView application) {
        return jobs.findByApplicationIdAndRetiredAtIsNull(application.id())
                .map(job -> viewOf(job, application))
                .orElseGet(CertificateCheckView::none);
    }

    private CertificateCheckView viewOf(CertificateCheckJob job, ApplicationView application) {
        if (job.getStatus() != Status.DONE) {
            return CertificateCheckView.waiting(job.getStatus().name());
        }
        CertificateDetails details = detailsOf(job);
        List<CertificateFlag> flags =
                CertificateRules.flags(
                        details,
                        application.organizerName(),
                        application.teardownEnd(),
                        city.timeZone());
        return new CertificateCheckView(Status.DONE.name(), details, flags);
    }

    private CertificateCheckRecord recordOf(CertificateCheckJob job) {
        return new CertificateCheckRecord(
                job.getId(),
                job.getStatus().name(),
                job.getCreatedAt(),
                job.getRetiredAt(),
                job.getSourceText(),
                job.getDetails() == null ? null : detailsOf(job),
                job.call());
    }

    private CertificateDetails detailsOf(CertificateCheckJob job) {
        return json.readValue(job.getDetails(), CertificateDetails.class);
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
