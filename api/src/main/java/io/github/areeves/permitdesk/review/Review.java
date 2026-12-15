package io.github.areeves.permitdesk.review;

import io.github.areeves.permitdesk.identity.Department;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/** One department's review of one application. */
@Entity
@Table(name = "review")
class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long applicationId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id")
    private Department department;

    @Enumerated(EnumType.STRING)
    private ReviewStatus status;

    private Instant createdAt;

    private String comment;

    protected Review() {}

    Review(long applicationId, Department department, Instant now) {
        this.applicationId = applicationId;
        this.department = department;
        this.status = ReviewStatus.PENDING;
        this.createdAt = now;
    }

    void decide(ReviewStatus decision, String comment) {
        this.status = decision;
        this.comment = comment;
    }

    /** Puts the review back in the department's queue. The history keeps what it said before. */
    void reopen() {
        this.status = ReviewStatus.PENDING;
        this.comment = null;
    }

    long getApplicationId() {
        return applicationId;
    }

    String getComment() {
        return comment;
    }

    Department getDepartment() {
        return department;
    }

    ReviewStatus getStatus() {
        return status;
    }
}
