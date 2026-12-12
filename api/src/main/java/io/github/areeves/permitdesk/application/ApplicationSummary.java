package io.github.areeves.permitdesk.application;

import java.time.Instant;

record ApplicationSummary(
        long id,
        String eventName,
        ApplicationStatus status,
        Instant eventStart,
        Instant updatedAt) {

    static ApplicationSummary from(Application application) {
        return new ApplicationSummary(
                application.getId(),
                application.getEventName(),
                application.getStatus(),
                application.getEventStart(),
                application.getUpdatedAt());
    }
}
