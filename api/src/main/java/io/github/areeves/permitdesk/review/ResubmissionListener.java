package io.github.areeves.permitdesk.review;

import io.github.areeves.permitdesk.application.ApplicationResubmitted;
import io.github.areeves.permitdesk.application.ApplicationView;
import io.github.areeves.permitdesk.identity.DepartmentService;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Puts a resubmitted application back in front of the departments that need to see it again. Runs
 * in the applicant's transaction.
 */
@Component
class ResubmissionListener {

    private final ReviewRepository reviews;
    private final ReviewedDetailsRepository reviewed;
    private final DepartmentService departments;
    private final Clock clock;

    ResubmissionListener(
            ReviewRepository reviews,
            ReviewedDetailsRepository reviewed,
            DepartmentService departments,
            Clock clock) {
        this.reviews = reviews;
        this.reviewed = reviewed;
        this.departments = departments;
        this.clock = clock;
    }

    @EventListener
    void on(ApplicationResubmitted event) {
        ApplicationView application = event.application();
        var before = reviewed.findById(application.id()).orElseThrow().toDetails();
        var after = ReviewedDetails.of(application).toDetails();
        boolean everyone = ResubmissionRules.venueOrTimesChanged(before, after);
        Set<String> rerouted = ResubmissionRules.routingChanged(before, after);

        List<Review> current = reviews.findByApplicationIdOrderByIdAsc(application.id());
        for (Review review : current) {
            if (everyone
                    || review.getStatus() == ReviewStatus.CHANGES_REQUESTED
                    || rerouted.contains(review.getDepartment().getCode())) {
                review.reopen();
            }
        }

        // A department the new details call for joins the review.
        Set<String> included =
                current.stream()
                        .map(review -> review.getDepartment().getCode())
                        .collect(Collectors.toSet());
        Set<String> suggested = RoutingRules.suggest(RoutingFacts.of(application)).keySet();
        rerouted.stream()
                .filter(code -> suggested.contains(code) && !included.contains(code))
                .forEach(code ->
                        reviews.save(
                                new Review(
                                        application.id(),
                                        departments.findByCode(code).orElseThrow(),
                                        clock.instant())));
    }
}
