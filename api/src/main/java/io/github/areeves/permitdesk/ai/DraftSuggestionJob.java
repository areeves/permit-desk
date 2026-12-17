package io.github.areeves.permitdesk.ai;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The latest request for suggestions on one application, and what came of it. */
@Entity
@Table(name = "draft_suggestion")
class DraftSuggestionJob {

    enum Status {
        PENDING,
        DONE,
        FAILED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long applicationId;

    @Enumerated(EnumType.STRING)
    private Status status;

    private String description;
    private String timeZone;
    private Instant createdAt;
    private String suggestion;
    private String unchecked = "";
    private String model;
    private String promptVersion;
    private Long latencyMs;
    private Integer inputTokens;
    private Integer outputTokens;

    protected DraftSuggestionJob() {}

    DraftSuggestionJob(long applicationId, String description, ZoneId zone, Instant now) {
        this.applicationId = applicationId;
        this.status = Status.PENDING;
        this.description = description;
        this.timeZone = zone.getId();
        this.createdAt = now;
    }

    void succeed(String suggestion, Collection<String> unchecked, AiCall call) {
        this.status = Status.DONE;
        this.description = null;
        this.suggestion = suggestion;
        this.unchecked = String.join(",", unchecked);
        this.model = call.model();
        this.promptVersion = call.promptVersion();
        this.latencyMs = call.latency().toMillis();
        this.inputTokens = call.inputTokens();
        this.outputTokens = call.outputTokens();
    }

    void fail() {
        this.status = Status.FAILED;
        this.description = null;
    }

    void markChecked(Collection<String> fields) {
        Set<String> left = new LinkedHashSet<>(getUnchecked());
        left.removeAll(fields);
        this.unchecked = String.join(",", left);
    }

    List<String> getUnchecked() {
        return unchecked.isEmpty() ? List.of() : List.of(unchecked.split(","));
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

    String getDescription() {
        return description;
    }

    ZoneId getZone() {
        return ZoneId.of(timeZone);
    }

    String getSuggestion() {
        return suggestion;
    }
}
