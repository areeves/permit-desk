package io.github.areeves.permitdesk.application;

public enum ApplicationStatus {
    DRAFT,
    SUBMITTED,
    IN_REVIEW,
    CHANGES_REQUESTED,
    APPROVED,
    REJECTED,
    ISSUED,
    WITHDRAWN;

    /** Whether the applicant may change the details. */
    boolean isEditable() {
        return this == DRAFT || this == CHANGES_REQUESTED;
    }
}
