package io.github.areeves.permitdesk.ai;

import io.github.areeves.permitdesk.ai.DraftSuggestionJob.Status;
import io.github.areeves.permitdesk.application.ApplicationService;
import io.github.areeves.permitdesk.application.ApplicationStatus;
import io.github.areeves.permitdesk.application.ApplicationView;
import io.github.areeves.permitdesk.application.SubmissionBlocker;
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

/** Requests for suggestions on an applicant's draft, and which of them still need checking. */
@Service
class DraftSuggestionService implements SubmissionBlocker {

    private static final Map<String, String> NAMES =
            Map.of(
                    "eventName", "event name",
                    "eventType", "type of event",
                    "venueId", "venue",
                    "expectedAttendance", "expected attendance",
                    "roadClosure", "answer for closing a road",
                    "alcohol", "answer for serving alcohol",
                    "foodVendors", "answer for food vendors",
                    "amplifiedSound", "answer for amplified sound",
                    "tents", "answer for tents or canopies",
                    "openFlame", "answer for open flame");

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
        return jobs.findByApplicationId(applicationId)
                .map(this::view)
                .orElseGet(DraftSuggestionView::none);
    }

    @Transactional
    DraftSuggestionView request(String email, long applicationId, String description, String zone) {
        applications.findOwned(email, applicationId);
        ApplicationView application = applications.lockForBackgroundWork(applicationId);
        if (application.status() != ApplicationStatus.DRAFT) {
            throw conflict("Suggestions are only available for a draft.");
        }
        Optional<DraftSuggestionJob> previous = jobs.findByApplicationId(applicationId);
        previous.ifPresent(this::replace);
        var job = new DraftSuggestionJob(applicationId, description, zoneOf(zone), clock.instant());
        return view(jobs.saveAndFlush(job));
    }

    @Transactional
    DraftSuggestionView markChecked(
            String email, long applicationId, long jobId, Collection<String> fields) {
        applications.findOwned(email, applicationId);
        DraftSuggestionJob job =
                jobs.findForUpdate(jobId)
                        .filter(found -> found.getApplicationId() == applicationId)
                        .orElseThrow(() -> conflict("These suggestions were replaced. Reload."));
        job.markChecked(fields);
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

    @Override
    @Transactional(readOnly = true)
    public Map<String, String> problems(long applicationId) {
        Map<String, String> problems = new LinkedHashMap<>();
        List<String> unchecked =
                jobs.findByApplicationId(applicationId)
                        .map(DraftSuggestionJob::getUnchecked)
                        .orElseGet(List::of);
        for (String field : unchecked) {
            problems.put("suggestions." + field, "Check the suggested " + NAMES.get(field) + ".");
        }
        return problems;
    }

    /** Makes way for a new request. Unchecked values may already be saved, so they come first. */
    private void replace(DraftSuggestionJob previous) {
        if (previous.getStatus() == Status.PENDING) {
            throw conflict("Suggestions are already being prepared.");
        }
        if (!previous.getUnchecked().isEmpty()) {
            throw conflict("Check the current suggestions before asking for new ones.");
        }
        jobs.delete(previous);
        jobs.flush();
    }

    private DraftSuggestionView view(DraftSuggestionJob job) {
        String stored = job.getSuggestion();
        SuggestedForm suggestion =
                stored == null ? null : json.readValue(stored, SuggestedForm.class);
        return new DraftSuggestionView(
                job.getStatus().name(), job.getId(), suggestion, job.getUnchecked());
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
