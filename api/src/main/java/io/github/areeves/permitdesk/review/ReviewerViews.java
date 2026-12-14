package io.github.areeves.permitdesk.review;

import io.github.areeves.permitdesk.application.ApplicationView;
import io.github.areeves.permitdesk.application.HistoryView;
import io.github.areeves.permitdesk.application.RequirementView;
import io.github.areeves.permitdesk.review.CoordinatorViews.ReviewView;
import java.util.List;

/** What the reviewer's screens receive. The queue uses the coordinator's {@code QueueItem}. */
final class ReviewerViews {

    private ReviewerViews() {}

    record ReviewDetail(
            ApplicationView application,
            ReviewView review,
            List<RequirementView> documents,
            List<HistoryView> history) {}
}
