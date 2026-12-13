package io.github.areeves.permitdesk.application;

import static io.github.areeves.permitdesk.application.ApplicationStatus.APPROVED;
import static io.github.areeves.permitdesk.application.ApplicationStatus.CHANGES_REQUESTED;
import static io.github.areeves.permitdesk.application.ApplicationStatus.DRAFT;
import static io.github.areeves.permitdesk.application.ApplicationStatus.IN_REVIEW;
import static io.github.areeves.permitdesk.application.ApplicationStatus.ISSUED;
import static io.github.areeves.permitdesk.application.ApplicationStatus.REJECTED;
import static io.github.areeves.permitdesk.application.ApplicationStatus.SUBMITTED;
import static io.github.areeves.permitdesk.application.ApplicationStatus.WITHDRAWN;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Every allowed status change. See docs/architecture/workflow.md. */
final class ApplicationWorkflow {

    private static final Map<ApplicationStatus, Set<ApplicationStatus>> ALLOWED =
            Map.of(
                    DRAFT, EnumSet.of(SUBMITTED, WITHDRAWN),
                    SUBMITTED, EnumSet.of(IN_REVIEW, CHANGES_REQUESTED, WITHDRAWN),
                    IN_REVIEW, EnumSet.of(CHANGES_REQUESTED, APPROVED, REJECTED, WITHDRAWN),
                    CHANGES_REQUESTED, EnumSet.of(SUBMITTED, IN_REVIEW, WITHDRAWN),
                    APPROVED, EnumSet.of(ISSUED, WITHDRAWN));

    private ApplicationWorkflow() {}

    static boolean canMove(ApplicationStatus from, ApplicationStatus to) {
        return ALLOWED.getOrDefault(from, Set.of()).contains(to);
    }
}
