package io.github.areeves.permitdesk.review;

enum ReviewDecision {
    APPROVE(ReviewStatus.APPROVED),
    REJECT(ReviewStatus.REJECTED),
    REQUEST_CHANGES(ReviewStatus.CHANGES_REQUESTED);

    private final ReviewStatus result;

    ReviewDecision(ReviewStatus result) {
        this.result = result;
    }

    ReviewStatus result() {
        return result;
    }

    boolean needsComment() {
        return this != APPROVE;
    }
}
