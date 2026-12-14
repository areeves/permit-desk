package io.github.areeves.permitdesk.application;

import io.github.areeves.permitdesk.common.ActorType;
import io.github.areeves.permitdesk.identity.User;
import io.github.areeves.permitdesk.identity.UserService;
import io.github.areeves.permitdesk.venue.Venue;
import io.github.areeves.permitdesk.venue.VenueService;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Applicants' own applications. Someone else's application looks like it does not exist. */
@Service
public class ApplicationService {

    private final ApplicationRepository applications;
    private final HistoryEntryRepository history;
    private final AttachmentRepository attachments;
    private final UserService users;
    private final VenueService venues;
    private final Clock clock;

    ApplicationService(
            ApplicationRepository applications,
            HistoryEntryRepository history,
            AttachmentRepository attachments,
            UserService users,
            VenueService venues,
            Clock clock) {
        this.applications = applications;
        this.history = history;
        this.attachments = attachments;
        this.users = users;
        this.venues = venues;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    List<ApplicationSummary> list(String email) {
        User user = users.requireByEmail(email);
        return applications.findByOwnerIdOrderByUpdatedAtDesc(user.getId()).stream()
                .map(ApplicationSummary::from)
                .toList();
    }

    @Transactional
    ApplicationView create(String email, ApplicationForm form) {
        User user = users.requireByEmail(email);
        var now = clock.instant();
        Application application = new Application(user, now);
        application.apply(form, venueFor(form), now);
        applications.saveAndFlush(application);
        record(application, user, HistoryAction.CREATED, null);
        return ApplicationView.from(application);
    }

    /** Submitted applications that no one has routed yet, soonest event first. */
    @Transactional(readOnly = true)
    public List<ApplicationView> awaitingRouting() {
        return applications
                .findByStatusOrderByEventStartAscIdAsc(ApplicationStatus.SUBMITTED)
                .stream()
                .map(ApplicationView::from)
                .toList();
    }

    /** Any application that has left draft. Drafts belong to their applicant alone. */
    @Transactional(readOnly = true)
    public ApplicationView findForStaff(long id) {
        return ApplicationView.from(visibleToStaff(id));
    }

    /** Sends a submitted application to review on behalf of staff. */
    @Transactional
    public ApplicationView startReview(String actorEmail, long id) {
        User actor = users.requireByEmail(actorEmail);
        Application application = visibleToStaff(id);
        requireMove(application, ApplicationStatus.IN_REVIEW);
        return move(application, actor, ApplicationStatus.IN_REVIEW, HistoryAction.ROUTED);
    }

    @Transactional(readOnly = true)
    ApplicationView get(String email, long id) {
        return ApplicationView.from(owned(email, id));
    }

    @Transactional
    ApplicationView update(String email, long id, ApplicationForm form) {
        Application application = owned(email, id);
        if (form.version() == null || form.version() != application.getVersion()) {
            throw conflict("This application was changed elsewhere. Reload it and try again.");
        }
        if (!application.getStatus().isEditable()) {
            throw conflict("This application can no longer be edited.");
        }
        application.apply(form, venueFor(form), clock.instant());
        applications.saveAndFlush(application);
        return ApplicationView.from(application);
    }

    @Transactional
    ApplicationView submit(String email, long id) {
        User user = users.requireByEmail(email);
        Application application = owned(user, id);
        requireMove(application, ApplicationStatus.SUBMITTED);
        Map<String, String> problems = new LinkedHashMap<>(SubmissionCheck.problems(application));
        problems.putAll(AttachmentRequirements.missing(application, uploadedKinds(id)));
        if (!problems.isEmpty()) {
            throw new ApplicationIncompleteException(problems);
        }
        return move(application, user, ApplicationStatus.SUBMITTED, HistoryAction.SUBMITTED);
    }

    @Transactional
    ApplicationView withdraw(String email, long id) {
        User user = users.requireByEmail(email);
        Application application = owned(user, id);
        requireMove(application, ApplicationStatus.WITHDRAWN);
        return move(application, user, ApplicationStatus.WITHDRAWN, HistoryAction.WITHDRAWN);
    }

    @Transactional(readOnly = true)
    List<HistoryView> history(String email, long id) {
        Application application = owned(email, id);
        return history.findByApplicationIdOrderByOccurredAtAscIdAsc(application.getId()).stream()
                .map(HistoryView::from)
                .toList();
    }

    private ApplicationView move(
            Application application, User user, ApplicationStatus next, HistoryAction action) {
        ApplicationStatus previous = application.getStatus();
        application.moveTo(next, clock.instant());
        applications.saveAndFlush(application);
        record(application, user, action, previous);
        return ApplicationView.from(application);
    }

    private void record(
            Application application, User user, HistoryAction action, ApplicationStatus from) {
        history.save(
                new HistoryEntry(
                        application,
                        clock.instant(),
                        ActorType.PERSON,
                        user,
                        action,
                        from,
                        application.getStatus()));
    }

    private Set<AttachmentKind> uploadedKinds(long applicationId) {
        return attachments.findByApplicationId(applicationId).stream()
                .map(Attachment::getKind)
                .collect(Collectors.toSet());
    }

    private void requireMove(Application application, ApplicationStatus next) {
        if (!ApplicationWorkflow.canMove(application.getStatus(), next)) {
            throw conflict(
                    "An application that is %s cannot be moved to %s."
                            .formatted(application.getStatus(), next));
        }
    }

    private Venue venueFor(ApplicationForm form) {
        if (form.venueId() == null) {
            return null;
        }
        return venues.find(form.venueId())
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown venue."));
    }

    private Application visibleToStaff(long id) {
        return applications
                .findById(id)
                .filter(application -> application.getStatus() != ApplicationStatus.DRAFT)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "No such application."));
    }

    Application owned(String email, long id) {
        return owned(users.requireByEmail(email), id);
    }

    Application owned(User user, long id) {
        return applications
                .findByIdAndOwnerId(id, user.getId())
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "No such application."));
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
