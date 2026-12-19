package io.github.areeves.permitdesk.ai;

import io.github.areeves.permitdesk.ai.DraftSuggestionJob.Status;
import io.github.areeves.permitdesk.application.ApplicationService;
import io.github.areeves.permitdesk.application.ApplicationStatus;
import io.github.areeves.permitdesk.application.ApplicationView;
import io.github.areeves.permitdesk.venue.VenueService;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Requests for suggestions on an applicant's draft, and which of them still need checking. Every
 * request is kept. The newest one for an application is the current one.
 */
@Service
class DraftSuggestionService {

    private final DraftSuggestionRepository jobs;
    private final ApplicationService applications;
    private final VenueService venues;
    private final JsonMapper json;
    private final Clock clock;

    DraftSuggestionService(
            DraftSuggestionRepository jobs,
            ApplicationService applications,
            VenueService venues,
            JsonMapper json,
            Clock clock) {
        this.jobs = jobs;
        this.applications = applications;
        this.venues = venues;
        this.json = json;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    DraftSuggestionView current(String email, long applicationId) {
        applications.findOwned(email, applicationId);
        return jobs.findFirstByApplicationIdOrderByIdDesc(applicationId)
                .map(this::view)
                .orElseGet(DraftSuggestionView::none);
    }

    /** Every request for the application, newest first, for a coordinator. */
    @Transactional(readOnly = true)
    List<DraftRequestRecord> history(long applicationId) {
        applications.findForStaff(applicationId);
        return jobs.findByApplicationIdOrderByIdDesc(applicationId).stream()
                .map(this::recordOf)
                .toList();
    }

    @Transactional
    DraftSuggestionView request(String email, long applicationId, String description, String zone) {
        applications.findOwned(email, applicationId);
        ApplicationView application = applications.lockForBackgroundWork(applicationId);
        if (application.status() != ApplicationStatus.DRAFT) {
            throw conflict("Suggestions are only available for a draft.");
        }
        Optional<DraftSuggestionJob> previous =
                jobs.findFirstByApplicationIdOrderByIdDesc(applicationId);
        previous.ifPresent(this::requireSettled);
        var job = new DraftSuggestionJob(applicationId, description, zoneOf(zone), clock.instant());
        return view(jobs.saveAndFlush(job));
    }

    @Transactional
    DraftSuggestionView markChecked(
            String email, long applicationId, long jobId, Collection<String> fields) {
        ApplicationView application = applications.findOwned(email, applicationId);
        DraftSuggestionJob job =
                jobs.findForUpdate(jobId)
                        .filter(found -> found.getApplicationId() == applicationId)
                        .filter(this::isCurrent)
                        .orElseThrow(() -> conflict("These suggestions were replaced. Reload."));
        List<String> newlyChecked = job.getUnchecked().stream().filter(fields::contains).toList();
        job.markChecked(fields);
        recordAccepted(job, application, newlyChecked);
        return view(job);
    }

    /** The oldest job waiting to run. */
    @Transactional(readOnly = true)
    Optional<DraftSuggestionJob> nextPending() {
        return jobs.findFirstByStatusOrderByIdAsc(Status.PENDING);
    }

    @Transactional
    void complete(long jobId, long applicationId, AiResult<DraftSuggestion> result) {
        // The application first, then the job: the same order as a new request.
        ApplicationView saved = applications.lockForBackgroundWork(applicationId);
        Optional<DraftSuggestionJob> job = jobs.findForUpdate(jobId);
        if (job.isEmpty()) {
            return;
        }
        SuggestedForm form = SuggestedForm.from(result.value(), venues.all());
        boolean draft = saved.status() == ApplicationStatus.DRAFT;
        List<String> unchecked = draft ? form.differencesFrom(saved) : List.of();
        job.get().succeed(json.writeValueAsString(form), unchecked, result.call());
    }

    @Transactional
    void fail(long jobId) {
        jobs.findForUpdate(jobId).ifPresent(DraftSuggestionJob::fail);
    }

    /**
     * A new request may follow a settled one. Unchecked values may already be saved, so they come
     * first.
     */
    private void requireSettled(DraftSuggestionJob previous) {
        if (previous.getStatus() == Status.PENDING) {
            throw conflict("Suggestions are already being prepared.");
        }
        if (!previous.getUnchecked().isEmpty()) {
            throw conflict("Check the current suggestions before asking for new ones.");
        }
    }

    private boolean isCurrent(DraftSuggestionJob job) {
        return jobs.findFirstByApplicationIdOrderByIdDesc(job.getApplicationId())
                .map(DraftSuggestionJob::getId)
                .filter(job.getId()::equals)
                .isPresent();
    }

    /** Keeps what the application holds for the fields just checked, next to the suggestion. */
    private void recordAccepted(
            DraftSuggestionJob job, ApplicationView application, List<String> fields) {
        if (fields.isEmpty()) {
            return;
        }
        Map<String, Object> accepted = acceptedOf(job);
        accepted.putAll(SuggestedForm.savedValues(application, fields));
        job.recordAccepted(json.writeValueAsString(accepted));
    }

    private Map<String, Object> acceptedOf(DraftSuggestionJob job) {
        Map<String, Object> accepted = new LinkedHashMap<>();
        Map<?, ?> stored = json.readValue(job.getAccepted(), Map.class);
        stored.forEach((field, value) -> accepted.put(String.valueOf(field), value));
        return accepted;
    }

    private SuggestedForm suggestionOf(DraftSuggestionJob job) {
        String stored = job.getSuggestion();
        return stored == null ? null : json.readValue(stored, SuggestedForm.class);
    }

    private DraftSuggestionView view(DraftSuggestionJob job) {
        return new DraftSuggestionView(
                job.getStatus().name(), job.getId(), suggestionOf(job), job.getUnchecked());
    }

    private DraftRequestRecord recordOf(DraftSuggestionJob job) {
        return new DraftRequestRecord(
                job.getId(),
                job.getStatus().name(),
                job.getCreatedAt(),
                job.getDescription(),
                suggestionOf(job),
                acceptedOf(job),
                job.getUnchecked(),
                job.call());
    }

    private static ZoneId zoneOf(String zone) {
        if (zone == null || !ZoneId.getAvailableZoneIds().contains(zone)) {
            return ZoneOffset.UTC;
        }
        try {
            return ZoneId.of(zone);
        } catch (DateTimeException e) {
            return ZoneOffset.UTC;
        }
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
