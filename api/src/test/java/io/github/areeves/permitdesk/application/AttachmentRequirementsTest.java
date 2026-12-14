package io.github.areeves.permitdesk.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AttachmentRequirementsTest {

    @Test
    void everyEventNeedsInsurance() {
        assertThat(AttachmentRequirements.required(applicationWith(false, false, false)))
                .containsOnlyKeys(AttachmentKind.INSURANCE_CERTIFICATE);
    }

    @Test
    void tentsOrFoodVendorsNeedASitePlan() {
        assertThat(AttachmentRequirements.required(applicationWith(true, false, false)))
                .containsEntry(AttachmentKind.SITE_PLAN, "Needed because the event has tents.");
        assertThat(AttachmentRequirements.required(applicationWith(false, true, false)))
                .containsEntry(
                        AttachmentKind.SITE_PLAN, "Needed because the event has food vendors.");
        assertThat(AttachmentRequirements.required(applicationWith(true, true, false)))
                .containsEntry(
                        AttachmentKind.SITE_PLAN,
                        "Needed because the event has tents and food vendors.");
    }

    @Test
    void aRoadClosureNeedsARouteMap() {
        assertThat(AttachmentRequirements.required(applicationWith(false, false, true)))
                .containsKey(AttachmentKind.ROUTE_MAP);
    }

    @Test
    void missingListsOnlyWhatHasNotBeenUploaded() {
        Map<String, String> missing =
                AttachmentRequirements.missing(
                        applicationWith(true, false, true),
                        Set.of(AttachmentKind.INSURANCE_CERTIFICATE));

        assertThat(missing)
                .containsOnlyKeys("attachments.SITE_PLAN", "attachments.ROUTE_MAP")
                .containsEntry("attachments.SITE_PLAN", "Upload the site plan.");
    }

    private static Application applicationWith(boolean tents, boolean vendors, boolean road) {
        var now = Instant.parse("2027-01-01T00:00:00Z");
        var form =
                new ApplicationForm(
                        null, null, null, null, null, null, null, null, null, null, null, road,
                        false, vendors, false, tents, false, null);
        Application application = new Application(null, now);
        application.apply(form, null, now);
        return application;
    }
}
