package io.github.areeves.permitdesk.review;

import io.github.areeves.permitdesk.application.ApplicationService;
import io.github.areeves.permitdesk.application.ApplicationStatus;
import io.github.areeves.permitdesk.application.ApplicationView;
import io.github.areeves.permitdesk.application.AttachmentService;
import io.github.areeves.permitdesk.identity.UserService;
import io.github.areeves.permitdesk.review.CoordinatorViews.QueueItem;
import io.github.areeves.permitdesk.review.CoordinatorViews.ReviewView;
import io.github.areeves.permitdesk.review.ReviewerViews.ReviewDetail;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * A reviewer's work, limited to their own department. An application that was never sent to that
 * department looks like it does not exist.
 */
@Service
class ReviewerService {

    private final ApplicationService applications;
    private final AttachmentService attachments;
    private final UserService users;
    private final ReviewRepository reviews;
    private final ReviewedDetailsRepository reviewed;

    ReviewerService(
            ApplicationService applications,
            AttachmentService attachments,
            UserService users,
            ReviewRepository reviews,
            ReviewedDetailsRepository reviewed) {
        this.applications = applications;
        this.attachments = attachments;
        this.users = users;
        this.reviews = reviews;
        this.reviewed = reviewed;
    }

    /** Applications waiting for this department's decision, soonest event first. */
    @Transactional(readOnly = true)
    List<QueueItem> queue(String email) {
        Set<Long> waiting =
                reviews
                        .findByDepartmentCodeAndStatus(departmentOf(email), ReviewStatus.PENDING)
                        .stream()
                        .map(Review::getApplicationId)
                        .collect(Collectors.toSet());
        return applications.inReview().stream()
                .filter(application -> waiting.contains(application.id()))
                .map(QueueItem::from)
                .toList();
    }

    @Transactional(readOnly = true)
    ReviewDetail detail(String email, long id) {
        return detailOf(ownReview(email, id));
    }

    @Transactional(readOnly = true)
    AttachmentService.Download download(String email, long id, long attachmentId) {
        ownReview(email, id);
        return attachments.downloadForStaff(id, attachmentId);
    }

    @Transactional
    ReviewDetail decide(String email, long id, DecisionRequest request) {
        ReviewDecision decision = request.decision();
        String comment = clean(request.comment());
        if (decision.needsComment() && comment == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Say why in a comment to reject or request changes.");
        }
        // Lock first, so what is read below cannot change until this decision is saved.
        ApplicationView application = applications.lockForDecision(id);
        Review review = ownReview(email, id);
        if (application.status() != ApplicationStatus.IN_REVIEW) {
            throw conflict("This application is not in review.");
        }
        if (request.revision() != application.revision()) {
            throw conflict("The applicant has changed this application. Reload it and try again.");
        }
        if (review.getStatus() != ReviewStatus.PENDING) {
            throw conflict("Your department has already decided.");
        }
        review.decide(decision.result(), comment);
        switch (decision) {
            case APPROVE ->
                    applications.recordApproval(email, id, comment, everyDepartmentApproved(id));
            case REJECT -> applications.recordRejection(email, id, comment);
            case REQUEST_CHANGES -> {
                reviewed.save(ReviewedDetails.of(application));
                applications.recordChangeRequest(email, id, comment);
            }
        }
        return detailOf(review);
    }

    private boolean everyDepartmentApproved(long applicationId) {
        return reviews.findByApplicationIdOrderByIdAsc(applicationId).stream()
                .allMatch(review -> review.getStatus() == ReviewStatus.APPROVED);
    }

    private ReviewDetail detailOf(Review review) {
        long id = review.getApplicationId();
        return new ReviewDetail(
                applications.findForStaff(id),
                ReviewView.from(review),
                attachments.requirementsForStaff(id),
                applications.historyForStaff(id));
    }

    private Review ownReview(String email, long applicationId) {
        return reviews.findByApplicationIdAndDepartmentCode(applicationId, departmentOf(email))
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "No such application."));
    }

    private String departmentOf(String email) {
        return users.requireByEmail(email).getDepartment().getCode();
    }

    private static String clean(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
