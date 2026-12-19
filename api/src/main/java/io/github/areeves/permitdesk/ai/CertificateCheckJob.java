package io.github.areeves.permitdesk.ai;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** The check of one application's certificate of insurance, and what came of it. */
@Entity
@Table(name = "certificate_check")
class CertificateCheckJob {

    enum Status {
        PENDING,
        DONE,
        FAILED,
        UNREADABLE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long applicationId;

    @Enumerated(EnumType.STRING)
    private Status status;

    private Instant createdAt;
    private String details;
    private String model;
    private String promptVersion;
    private Long latencyMs;
    private Integer inputTokens;
    private Integer outputTokens;

    protected CertificateCheckJob() {}

    CertificateCheckJob(long applicationId, Status status, Instant now) {
        this.applicationId = applicationId;
        this.status = status;
        this.createdAt = now;
    }

    void succeed(String details, AiCall call) {
        this.status = Status.DONE;
        this.details = details;
        this.model = call.model();
        this.promptVersion = call.promptVersion();
        this.latencyMs = call.latency().toMillis();
        this.inputTokens = call.inputTokens();
        this.outputTokens = call.outputTokens();
    }

    void markUnreadable() {
        this.status = Status.UNREADABLE;
    }

    void fail() {
        this.status = Status.FAILED;
    }

    /** Puts a failed check back in the queue. */
    void retry() {
        this.status = Status.PENDING;
    }

    Long getId() {
        return id;
    }

    long getApplicationId() {
        return applicationId;
    }

    Status getStatus() {
        return status;
    }

    String getDetails() {
        return details;
    }
}
