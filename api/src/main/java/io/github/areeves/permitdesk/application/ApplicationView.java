package io.github.areeves.permitdesk.application;

import java.time.Instant;

/** One application as the web app, and the review package, see it. */
public record ApplicationView(
        long id,
        long version,
        int revision,
        ApplicationStatus status,
        boolean editable,
        boolean withdrawable,
        String eventName,
        EventType eventType,
        Long venueId,
        String venueName,
        boolean venuePark,
        String organizerName,
        String organizerEmail,
        String organizerPhone,
        Instant setupStart,
        Instant eventStart,
        Instant eventEnd,
        Instant teardownEnd,
        Integer expectedAttendance,
        boolean roadClosure,
        boolean alcohol,
        boolean foodVendors,
        boolean amplifiedSound,
        boolean tents,
        boolean openFlame,
        Instant createdAt,
        Instant updatedAt) {

    static ApplicationView from(Application application) {
        var venue = application.getVenue();
        return new ApplicationView(
                application.getId(),
                application.getVersion(),
                application.getRevision(),
                application.getStatus(),
                application.getStatus().isEditable(),
                ApplicationWorkflow.canMove(application.getStatus(), ApplicationStatus.WITHDRAWN),
                application.getEventName(),
                application.getEventType(),
                venue == null ? null : venue.getId(),
                venue == null ? null : venue.getName(),
                venue != null && venue.isPark(),
                application.getOrganizerName(),
                application.getOrganizerEmail(),
                application.getOrganizerPhone(),
                application.getSetupStart(),
                application.getEventStart(),
                application.getEventEnd(),
                application.getTeardownEnd(),
                application.getExpectedAttendance(),
                application.isRoadClosure(),
                application.isAlcohol(),
                application.isFoodVendors(),
                application.isAmplifiedSound(),
                application.isTents(),
                application.isOpenFlame(),
                application.getCreatedAt(),
                application.getUpdatedAt());
    }
}
