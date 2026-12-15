package io.github.areeves.permitdesk.review;

import io.github.areeves.permitdesk.application.ApplicationStatus;
import io.github.areeves.permitdesk.application.ApplicationView;
import java.time.Instant;
import java.util.List;

/** What the coordinator's screens receive. */
final class CoordinatorViews {

    private CoordinatorViews() {}

    record QueueItem(
            long id,
            String eventName,
            String venueName,
            Instant eventStart,
            Integer expectedAttendance) {

        static QueueItem from(ApplicationView application) {
            return new QueueItem(
                    application.id(),
                    application.eventName(),
                    application.venueName(),
                    application.eventStart(),
                    application.expectedAttendance());
        }
    }

    /** A queue row, with how many other applications clash with it. */
    record CoordinatorQueueItem(
            long id,
            String eventName,
            String venueName,
            Instant eventStart,
            Integer expectedAttendance,
            int clashes) {

        static CoordinatorQueueItem from(ApplicationView application, int clashes) {
            return new CoordinatorQueueItem(
                    application.id(),
                    application.eventName(),
                    application.venueName(),
                    application.eventStart(),
                    application.expectedAttendance(),
                    clashes);
        }
    }

    /** Another application that wants the same venue at an overlapping time. */
    record ClashView(
            long id,
            String eventName,
            ApplicationStatus status,
            Instant setupStart,
            Instant teardownEnd) {

        static ClashView from(ApplicationView application) {
            return new ClashView(
                    application.id(),
                    application.eventName(),
                    application.status(),
                    application.setupStart(),
                    application.teardownEnd());
        }
    }

    record DepartmentView(String code, String name) {}

    record SuggestionView(String code, String name, List<String> reasons) {}

    record ReviewView(String code, String name, ReviewStatus status, String comment) {

        static ReviewView from(Review review) {
            return new ReviewView(
                    review.getDepartment().getCode(),
                    review.getDepartment().getName(),
                    review.getStatus(),
                    review.getComment());
        }
    }

    record RoutingDetail(
            ApplicationView application,
            List<SuggestionView> suggestions,
            List<DepartmentView> departments,
            List<ReviewView> reviews,
            List<ClashView> clashes) {}
}
