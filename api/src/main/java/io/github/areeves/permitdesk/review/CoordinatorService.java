package io.github.areeves.permitdesk.review;

import io.github.areeves.permitdesk.application.ApplicationService;
import io.github.areeves.permitdesk.application.ApplicationStatus;
import io.github.areeves.permitdesk.application.ApplicationView;
import io.github.areeves.permitdesk.application.HistoryView;
import io.github.areeves.permitdesk.identity.Department;
import io.github.areeves.permitdesk.identity.DepartmentService;
import io.github.areeves.permitdesk.review.CoordinatorViews.ClashView;
import io.github.areeves.permitdesk.review.CoordinatorViews.CoordinatorQueueItem;
import io.github.areeves.permitdesk.review.CoordinatorViews.DepartmentView;
import io.github.areeves.permitdesk.review.CoordinatorViews.ReviewView;
import io.github.areeves.permitdesk.review.CoordinatorViews.RoutingDetail;
import io.github.areeves.permitdesk.review.CoordinatorViews.SuggestionView;
import io.github.areeves.permitdesk.venue.ClashRules;
import io.github.areeves.permitdesk.venue.VenueService;
import java.time.Clock;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** The coordinator's work: seeing what is waiting and sending it to departments. */
@Service
class CoordinatorService {

    private final ApplicationService applications;
    private final DepartmentService departments;
    private final VenueService venues;
    private final ReviewRepository reviews;
    private final Clock clock;

    CoordinatorService(
            ApplicationService applications,
            DepartmentService departments,
            VenueService venues,
            ReviewRepository reviews,
            Clock clock) {
        this.applications = applications;
        this.departments = departments;
        this.venues = venues;
        this.reviews = reviews;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    List<CoordinatorQueueItem> queue() {
        List<ApplicationView> holding = applications.holdingVenues();
        return applications.awaitingRouting().stream()
                .map(item -> CoordinatorQueueItem.from(item, clashesOf(item, holding).size()))
                .toList();
    }

    /** Approved applications waiting for a permit, soonest event first. */
    @Transactional(readOnly = true)
    List<CoordinatorQueueItem> awaitingPermit() {
        List<ApplicationView> holding = applications.holdingVenues();
        return applications.approved().stream()
                .map(item -> CoordinatorQueueItem.from(item, clashesOf(item, holding).size()))
                .toList();
    }

    /** Other applications that hold the same venue at an overlapping time, soonest first. */
    private static List<ApplicationView> clashesOf(
            ApplicationView application, List<ApplicationView> holding) {
        if (application.venueId() == null) {
            return List.of();
        }
        return holding.stream()
                .filter(other -> other.id() != application.id())
                .filter(other -> application.venueId().equals(other.venueId()))
                .filter(other ->
                        ClashRules.overlaps(
                                application.setupStart(),
                                application.teardownEnd(),
                                other.setupStart(),
                                other.teardownEnd()))
                .sorted(Comparator.comparing(ApplicationView::setupStart))
                .toList();
    }

    @Transactional(readOnly = true)
    RoutingDetail detail(long id) {
        return detailOf(applications.findForStaff(id));
    }

    /** Sends a submitted application to the chosen departments and starts its review. */
    @Transactional
    RoutingDetail confirmRouting(String coordinatorEmail, long id, List<String> codes) {
        List<Department> chosen = resolve(codes);
        ApplicationView application = applications.findForStaff(id);
        if (application.status() != ApplicationStatus.SUBMITTED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Only a submitted application can be sent to review.");
        }
        applications.startReview(coordinatorEmail, id);
        var now = clock.instant();
        for (Department department : chosen) {
            reviews.save(new Review(id, department, now));
        }
        return detailOf(applications.findForStaff(id));
    }

    /**
     * Issues the permit for an approved application. A permit already issued for the same venue at
     * an overlapping time stops it; a clash with an application that is only approved does not. See
     * docs/features/review-workflow.md.
     */
    @Transactional
    RoutingDetail issuePermit(String coordinatorEmail, long id) {
        ApplicationView application = applications.lockForDecision(id);
        if (application.status() != ApplicationStatus.APPROVED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Only an approved application can be issued a permit.");
        }
        if (application.venueId() != null) {
            // Take the venue before looking at who else holds it, so two permits for one
            // venue cannot both pass the check.
            venues.lock(application.venueId());
        }
        List<String> blockers =
                clashesOf(application, applications.holdingVenues()).stream()
                        .filter(other -> other.status() == ApplicationStatus.ISSUED)
                        .map(other -> other.eventName() == null ? "Untitled" : other.eventName())
                        .toList();
        if (!blockers.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A permit is already issued for this venue at an overlapping time: "
                            + String.join(", ", blockers)
                            + ".");
        }
        applications.issuePermit(coordinatorEmail, id);
        return detailOf(applications.findForStaff(id));
    }

    @Transactional(readOnly = true)
    List<HistoryView> history(long id) {
        return applications.historyForStaff(id);
    }

    private List<Department> resolve(List<String> codes) {
        return new LinkedHashSet<>(codes)
                .stream()
                        .map(code ->
                                departments
                                        .findByCode(code)
                                        .orElseThrow(() ->
                                                new ResponseStatusException(
                                                        HttpStatus.BAD_REQUEST,
                                                        "Unknown department " + code + ".")))
                        .toList();
    }

    private RoutingDetail detailOf(ApplicationView application) {
        Map<String, Department> byCode =
                departments.all().stream()
                        .collect(Collectors.toMap(Department::getCode, Function.identity()));
        List<SuggestionView> suggestions =
                RoutingRules.suggest(RoutingFacts.of(application)).entrySet().stream()
                        .map(entry ->
                                new SuggestionView(
                                        entry.getKey(),
                                        byCode.get(entry.getKey()).getName(),
                                        entry.getValue()))
                        .toList();
        List<DepartmentView> all =
                departments.all().stream()
                        .map(department ->
                                new DepartmentView(department.getCode(), department.getName()))
                        .toList();
        List<ReviewView> current =
                reviews.findByApplicationIdOrderByIdAsc(application.id()).stream()
                        .map(ReviewView::from)
                        .toList();
        List<ClashView> clashes =
                clashesOf(application, applications.holdingVenues()).stream()
                        .map(ClashView::from)
                        .toList();
        return new RoutingDetail(application, suggestions, all, current, clashes);
    }
}
