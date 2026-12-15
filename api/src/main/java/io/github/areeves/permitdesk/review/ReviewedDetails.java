package io.github.areeves.permitdesk.review;

import io.github.areeves.permitdesk.application.ApplicationView;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** What an application said when a department last asked for changes. */
@Entity
@Table(name = "reviewed_details")
class ReviewedDetails {

    @Id private Long applicationId;

    private Long venueId;
    private boolean venuePark;
    private Instant setupStart;
    private Instant eventStart;
    private Instant eventEnd;
    private Instant teardownEnd;
    private Integer expectedAttendance;
    private boolean roadClosure;
    private boolean alcohol;
    private boolean foodVendors;
    private boolean tents;
    private boolean openFlame;

    protected ReviewedDetails() {}

    static ReviewedDetails of(ApplicationView application) {
        ReviewedDetails details = new ReviewedDetails();
        details.applicationId = application.id();
        details.venueId = application.venueId();
        details.venuePark = application.venuePark();
        details.setupStart = application.setupStart();
        details.eventStart = application.eventStart();
        details.eventEnd = application.eventEnd();
        details.teardownEnd = application.teardownEnd();
        details.expectedAttendance = application.expectedAttendance();
        details.roadClosure = application.roadClosure();
        details.alcohol = application.alcohol();
        details.foodVendors = application.foodVendors();
        details.tents = application.tents();
        details.openFlame = application.openFlame();
        return details;
    }

    ResubmissionRules.Details toDetails() {
        return new ResubmissionRules.Details(
                venueId,
                setupStart,
                eventStart,
                eventEnd,
                teardownEnd,
                new RoutingFacts(
                        roadClosure,
                        expectedAttendance,
                        tents,
                        openFlame,
                        alcohol,
                        foodVendors,
                        venuePark));
    }
}
