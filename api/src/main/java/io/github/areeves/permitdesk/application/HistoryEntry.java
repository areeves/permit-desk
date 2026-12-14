package io.github.areeves.permitdesk.application;

import io.github.areeves.permitdesk.common.ActorType;
import io.github.areeves.permitdesk.identity.User;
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

/** One append-only line of an application's audit trail. */
@Entity
@Table(name = "history_entry")
class HistoryEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id")
    private Application application;

    private Instant occurredAt;

    @Enumerated(EnumType.STRING)
    private ActorType actorType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id")
    private User actor;

    @Enumerated(EnumType.STRING)
    private HistoryAction action;

    @Enumerated(EnumType.STRING)
    private ApplicationStatus fromStatus;

    @Enumerated(EnumType.STRING)
    private ApplicationStatus toStatus;

    private String comment;

    protected HistoryEntry() {}

    HistoryEntry(
            Application application,
            Instant occurredAt,
            ActorType actorType,
            User actor,
            HistoryAction action,
            ApplicationStatus fromStatus,
            ApplicationStatus toStatus,
            String comment) {
        this.application = application;
        this.occurredAt = occurredAt;
        this.actorType = actorType;
        this.actor = actor;
        this.action = action;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.comment = comment;
    }

    Instant getOccurredAt() {
        return occurredAt;
    }

    ActorType getActorType() {
        return actorType;
    }

    User getActor() {
        return actor;
    }

    HistoryAction getAction() {
        return action;
    }

    ApplicationStatus getFromStatus() {
        return fromStatus;
    }

    ApplicationStatus getToStatus() {
        return toStatus;
    }

    String getComment() {
        return comment;
    }
}
