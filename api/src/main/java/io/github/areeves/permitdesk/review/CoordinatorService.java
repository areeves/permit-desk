package io.github.areeves.permitdesk.review;

import io.github.areeves.permitdesk.application.ApplicationService;
import io.github.areeves.permitdesk.application.ApplicationStatus;
import io.github.areeves.permitdesk.application.ApplicationView;
import io.github.areeves.permitdesk.identity.Department;
import io.github.areeves.permitdesk.identity.DepartmentService;
import io.github.areeves.permitdesk.review.CoordinatorViews.DepartmentView;
import io.github.areeves.permitdesk.review.CoordinatorViews.QueueItem;
import io.github.areeves.permitdesk.review.CoordinatorViews.ReviewView;
import io.github.areeves.permitdesk.review.CoordinatorViews.RoutingDetail;
import io.github.areeves.permitdesk.review.CoordinatorViews.SuggestionView;
import java.time.Clock;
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
    private final ReviewRepository reviews;
    private final Clock clock;

    CoordinatorService(
            ApplicationService applications,
            DepartmentService departments,
            ReviewRepository reviews,
            Clock clock) {
        this.applications = applications;
        this.departments = departments;
        this.reviews = reviews;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    List<QueueItem> queue() {
        return applications.awaitingRouting().stream().map(QueueItem::from).toList();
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

    private List<Department> resolve(List<String> codes) {
        return new LinkedHashSet<>(codes)
                .stream()
                        .map(
                                code ->
                                        departments
                                                .findByCode(code)
                                                .orElseThrow(
                                                        () ->
                                                                new ResponseStatusException(
                                                                        HttpStatus.BAD_REQUEST,
                                                                        "Unknown department "
                                                                                + code
                                                                                + ".")))
                        .toList();
    }

    private RoutingDetail detailOf(ApplicationView application) {
        Map<String, Department> byCode =
                departments.all().stream()
                        .collect(Collectors.toMap(Department::getCode, Function.identity()));
        List<SuggestionView> suggestions =
                RoutingRules.suggest(RoutingFacts.of(application)).entrySet().stream()
                        .map(
                                entry ->
                                        new SuggestionView(
                                                entry.getKey(),
                                                byCode.get(entry.getKey()).getName(),
                                                entry.getValue()))
                        .toList();
        List<DepartmentView> all =
                departments.all().stream()
                        .map(department -> new DepartmentView(department.getCode(), department.getName()))
                        .toList();
        List<ReviewView> current =
                reviews.findByApplicationIdOrderByIdAsc(application.id()).stream()
                        .map(
                                review ->
                                        new ReviewView(
                                                review.getDepartment().getCode(),
                                                review.getDepartment().getName(),
                                                review.getStatus()))
                        .toList();
        return new RoutingDetail(application, suggestions, all, current);
    }
}
