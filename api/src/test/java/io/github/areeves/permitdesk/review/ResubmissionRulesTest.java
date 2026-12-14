package io.github.areeves.permitdesk.review;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.areeves.permitdesk.review.ResubmissionRules.Details;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ResubmissionRulesTest {

    private static final Instant TEN = Instant.parse("2027-06-01T10:00:00Z");

    private static Details details(long venueId, Instant start, int attendance, boolean alcohol) {
        return new Details(
                venueId,
                start,
                start,
                start,
                start,
                new RoutingFacts(false, attendance, false, false, alcohol, false, false));
    }

    @Test
    void aNewVenueOrTimeAffectsEveryone() {
        Details before = details(1, TEN, 100, false);

        assertThat(ResubmissionRules.venueOrTimesChanged(before, details(2, TEN, 100, false)))
                .isTrue();
        assertThat(
                        ResubmissionRules.venueOrTimesChanged(
                                before, details(1, TEN.plusSeconds(60), 100, false)))
                .isTrue();
        assertThat(ResubmissionRules.venueOrTimesChanged(before, details(1, TEN, 900, true)))
                .isFalse();
    }

    @Test
    void onlyDepartmentsWhoseReasonsChangedAreRerouted() {
        Details before = details(1, TEN, 100, false);

        assertThat(ResubmissionRules.routingChanged(before, details(1, TEN, 400, false))).isEmpty();
        assertThat(ResubmissionRules.routingChanged(before, details(1, TEN, 500, false)))
                .containsExactly("POLICE");
        assertThat(ResubmissionRules.routingChanged(details(1, TEN, 100, true), before))
                .containsExactly("POLICE");
    }
}
