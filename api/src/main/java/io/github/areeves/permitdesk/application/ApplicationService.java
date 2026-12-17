package io.github.areeves.permitdesk.application;

import io.github.areeves.permitdesk.common.ActorType;
import io.github.areeves.permitdesk.identity.User;
import io.github.areeves.permitdesk.identity.UserService;
import io.github.areeves.permitdesk.venue.Venue;
import io.github.areeves.permitdesk.venue.VenueService;
import java.time.Clock;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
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
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final List<SubmissionBlocker> blockers;

    ApplicationService(
            ApplicationRepository applications,
            HistoryEntryRepository history,
            AttachmentRepository attachments,
            UserService users,
            VenueService venues,
            ApplicationEventPublisher events,
            Clock clock,
            List<SubmissionBlocker> blockers) {
        this.blockers = blockers;
        this.applications = applications;
        this.history = history;
        this.attachments = attachments;
        this.users = users;
        this.venues = venues;
        this.events = events;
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
        record(application, user, HistoryAction.CREATED, null, null);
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

    /** Applications that hold a venue and times, so others can be checked against them. */
    @Transactional(readOnly = true)
    public List<ApplicationView> holdingVenues() {
        return applications
                .findByStatusIn(
                        Arrays.stream(ApplicationStatus.values())
                                .filter(ApplicationStatus::holdsVenue)
                                .toList())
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
        return move(application, actor, ApplicationStatus.IN_REVIEW, HistoryAction.ROUTED, null);
    }

    /** Applications that departments are reviewing now, soonest event first. */
    @Transactional(readOnly = true)
    public List<ApplicationView> inReview() {
        return applications
                .findByStatusOrderByEventStartAscIdAsc(ApplicationStatus.IN_REVIEW)
                .stream()
                .map(ApplicationView::from)
                .toList();
    }

    /** Approved applications that are waiting for a permit, soonest event first. */
    @Transactional(readOnly = true)
    public List<ApplicationView> approved() {
        return applications
                .findByStatusOrderByEventStartAscIdAsc(ApplicationStatus.APPROVED)
                .stream()
                .map(ApplicationView::from)
                .toList();
    }

    /** Issues the permit for an approved application on behalf of staff. */
    @Transactional
    public ApplicationView issuePermit(String actorEmail, long id) {
        User actor = users.requireByEmail(actorEmail);
        Application application = visibleToStaff(id);
        requireMove(application, ApplicationStatus.ISSUED);
        return move(
                application, actor, ApplicationStatus.ISSUED, HistoryAction.PERMIT_ISSUED, null);
    }

    /** The history of any application that has left draft. */
    @Transactional(readOnly = true)
    public List<HistoryView> historyForStaff(long id) {
        return historyOf(visibleToStaff(id));
    }

    /**
     * Reads an application and holds it until the caller's transaction ends. Call this before
     * reading anything that a decision depends on.
     */
    @Transactional
    public ApplicationView lockForDecision(long id) {
        return ApplicationView.from(
                applications
                        .findForUpdate(id)
                        .filter(application -> application.getStatus() != ApplicationStatus.DRAFT)
                        .orElseThrow(ApplicationService::notFound));
    }

    /** One department approved. The application is approved once every department has. */
    @Transactional
    public void recordApproval(String actorEmail, long id, String comment, boolean allApproved) {
        decide(
                actorEmail,
                id,
                allApproved ? ApplicationStatus.APPROVED : ApplicationStatus.IN_REVIEW,
                HistoryAction.REVIEW_APPROVED,
                comment);
    }

    @Transactional
    public void recordRejection(String actorEmail, long id, String comment) {
        decide(actorEmail, id, ApplicationStatus.REJECTED, HistoryAction.REVIEW_REJECTED, comment);
    }

    @Transactional
    public void recordChangeRequest(String actorEmail, long id, String comment) {
        decide(
                actorEmail,
                id,
                ApplicationStatus.CHANGES_REQUESTED,
                HistoryAction.CHANGES_REQUESTED,
                comment);
    }

    /** One of the applicant's own applications, for other modules that act on their behalf. */
    @Transactional(readOnly = true)
    public ApplicationView findOwned(String email, long id) {
        return ApplicationView.from(owned(email, id));
    }

    /** Reads an application for background work, which has no signed-in user to check. */
    @Transactional
    public ApplicationView lockForBackgroundWork(long id) {
        return ApplicationView.from(
                applications.findForUpdate(id).orElseThrow(ApplicationService::notFound));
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

    /** Submits a draft, or sends back an application that a department asked to change. */
    @Transactional
    ApplicationView submit(String email, long id) {
        User user = users.requireByEmail(email);
        Application application = owned(user, id);
        boolean resubmission =
                application.getStatus() == ApplicationStatus.CHANGES_REQUESTED
                        && history.existsByApplicationIdAndAction(id, HistoryAction.ROUTED);
        ApplicationStatus next =
                resubmission ? ApplicationStatus.IN_REVIEW : ApplicationStatus.SUBMITTED;
        requireMove(application, next);
        Map<String, String> problems = new LinkedHashMap<>(SubmissionCheck.problems(application));
        problems.putAll(AttachmentRequirements.missing(application, uploadedKinds(id)));
        for (SubmissionBlocker blocker : blockers) {
            problems.putAll(blocker.problems(id));
        }
        if (!problems.isEmpty()) {
            throw new ApplicationIncompleteException(problems);
        }
        if (!resubmission) {
            return move(application, user, next, HistoryAction.SUBMITTED, null);
        }
        application.startNewRevision();
        ApplicationView resubmitted =
                move(application, user, next, HistoryAction.RESUBMITTED, null);
        events.publishEvent(new ApplicationResubmitted(resubmitted));
        return resubmitted;
    }

    @Transactional
    ApplicationView withdraw(String email, long id) {
        User user = users.requireByEmail(email);
        Application application = owned(user, id);
        requireMove(application, ApplicationStatus.WITHDRAWN);
        return move(application, user, ApplicationStatus.WITHDRAWN, HistoryAction.WITHDRAWN, null);
    }

    @Transactional(readOnly = true)
    List<HistoryView> history(String email, long id) {
        return historyOf(owned(email, id));
    }

    private List<HistoryView> historyOf(Application application) {
        return history.findByApplicationIdOrderByOccurredAtAscIdAsc(application.getId()).stream()
                .map(HistoryView::from)
                .toList();
    }

    /** Records a department's decision, moving the application if {@code next} is new. */
    private void decide(
            String actorEmail,
            long id,
            ApplicationStatus next,
            HistoryAction action,
            String comment) {
        User actor = users.requireByEmail(actorEmail);
        Application application = visibleToStaff(id);
        if (application.getStatus() != ApplicationStatus.IN_REVIEW) {
            throw conflict("This application is not in review.");
        }
        if (next == ApplicationStatus.IN_REVIEW) {
            application.touch(clock.instant());
            applications.saveAndFlush(application);
            record(application, actor, action, ApplicationStatus.IN_REVIEW, comment);
        } else {
            move(application, actor, next, action, comment);
        }
    }

    private ApplicationView move(
            Application application,
            User user,
            ApplicationStatus next,
            HistoryAction action,
            String comment) {
        ApplicationStatus previous = application.getStatus();
        application.moveTo(next, clock.instant());
        applications.saveAndFlush(application);
        record(application, user, action, previous, comment);
        return ApplicationView.from(application);
    }

    private void record(
            Application application,
            User user,
            HistoryAction action,
            ApplicationStatus from,
            String comment) {
        history.save(
                new HistoryEntry(
                        application,
                        clock.instant(),
                        ActorType.PERSON,
                        user,
                        action,
                        from,
                        application.getStatus(),
                        comment));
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
                .orElseThrow(ApplicationService::notFound);
    }

    /** For callers that have already checked who is asking. */
    Application existing(long id) {
        return applications.findById(id).orElseThrow(ApplicationService::notFound);
    }

    Application owned(String email, long id) {
        return owned(users.requireByEmail(email), id);
    }

    Application owned(User user, long id) {
        return applications
                .findByIdAndOwnerId(id, user.getId())
                .orElseThrow(ApplicationService::notFound);
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "No such application.");
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
