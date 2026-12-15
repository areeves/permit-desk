package io.github.areeves.permitdesk.application;

import io.github.areeves.permitdesk.common.ActorType;
import java.time.Instant;

public record HistoryView(
        Instant at,
        ActorType actorType,
        String actorName,
        HistoryAction action,
        ApplicationStatus fromStatus,
        ApplicationStatus toStatus,
        String comment) {

    static HistoryView from(HistoryEntry entry) {
        var actor = entry.getActor();
        return new HistoryView(
                entry.getOccurredAt(),
                entry.getActorType(),
                actor == null ? null : actor.getDisplayName(),
                entry.getAction(),
                entry.getFromStatus(),
                entry.getToStatus(),
                entry.getComment());
    }
}
