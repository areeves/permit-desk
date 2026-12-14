package io.github.areeves.permitdesk.review;

import io.github.areeves.permitdesk.application.ApplicationView;

/** The parts of an application that routing rules look at. */
record RoutingFacts(
        boolean roadClosure,
        Integer expectedAttendance,
        boolean tents,
        boolean openFlame,
        boolean alcohol,
        boolean foodVendors,
        boolean venuePark) {

    static RoutingFacts of(ApplicationView application) {
        return new RoutingFacts(
                application.roadClosure(),
                application.expectedAttendance(),
                application.tents(),
                application.openFlame(),
                application.alcohol(),
                application.foodVendors(),
                application.venuePark());
    }
}
