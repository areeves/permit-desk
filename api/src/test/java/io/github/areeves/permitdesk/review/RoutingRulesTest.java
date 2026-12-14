package io.github.areeves.permitdesk.review;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RoutingRulesTest {

    private static final RoutingFacts QUIET =
            new RoutingFacts(false, 100, false, false, false, false, false);

    @Test
    void aQuietEventMatchesNoRule() {
        assertThat(RoutingRules.suggest(QUIET)).isEmpty();
    }

    @Test
    void aRoadClosureNeedsPoliceAndTransportation() {
        var facts = new RoutingFacts(true, 100, false, false, false, false, false);

        assertThat(RoutingRules.suggest(facts))
                .containsOnlyKeys("POLICE", "TRANSPORTATION")
                .containsEntry("POLICE", List.of("Closes a road"));
    }

    @Test
    void attendanceOfFiveHundredOrMoreNeedsPolice() {
        assertThat(RoutingRules.suggest(withAttendance(499))).isEmpty();
        assertThat(RoutingRules.suggest(withAttendance(500))).containsOnlyKeys("POLICE");
    }

    @Test
    void tentsOrOpenFlameNeedFire() {
        assertThat(
                        RoutingRules.suggest(
                                new RoutingFacts(false, 1, true, false, false, false, false)))
                .containsEntry("FIRE", List.of("Uses tents or canopies"));
        assertThat(
                        RoutingRules.suggest(
                                new RoutingFacts(false, 1, false, true, false, false, false)))
                .containsEntry("FIRE", List.of("Uses open flame"));
    }

    @Test
    void alcoholNeedsPoliceFoodNeedsHealthAParkNeedsParks() {
        assertThat(
                        RoutingRules.suggest(
                                new RoutingFacts(false, 1, false, false, true, false, false)))
                .containsOnlyKeys("POLICE");
        assertThat(
                        RoutingRules.suggest(
                                new RoutingFacts(false, 1, false, false, false, true, false)))
                .containsOnlyKeys("HEALTH");
        assertThat(
                        RoutingRules.suggest(
                                new RoutingFacts(false, 1, false, false, false, false, true)))
                .containsOnlyKeys("PARKS");
    }

    @Test
    void aDepartmentGetsEveryReasonThatAppliesToIt() {
        var facts = new RoutingFacts(true, 800, false, false, true, false, false);

        Map<String, List<String>> suggestions = RoutingRules.suggest(facts);

        assertThat(suggestions.get("POLICE"))
                .containsExactly("Closes a road", "Expects 500 people or more", "Serves alcohol");
    }

    @Test
    void missingAttendanceIsNotALargeEvent() {
        var facts = new RoutingFacts(false, null, false, false, false, false, false);

        assertThat(RoutingRules.suggest(facts)).isEmpty();
    }

    private static RoutingFacts withAttendance(int attendance) {
        return new RoutingFacts(false, attendance, false, false, false, false, false);
    }
}
