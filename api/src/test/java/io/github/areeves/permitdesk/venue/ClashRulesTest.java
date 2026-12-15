package io.github.areeves.permitdesk.venue;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class ClashRulesTest {

    private static Instant at(int hour) {
        return Instant.parse("2027-06-01T00:00:00Z").plusSeconds(hour * 3600L);
    }

    @Test
    void windowsThatOverlapClash() {
        assertThat(ClashRules.overlaps(at(8), at(18), at(16), at(22))).isTrue();
        assertThat(ClashRules.overlaps(at(16), at(22), at(8), at(18))).isTrue();
    }

    @Test
    void aWindowInsideAnotherClashes() {
        assertThat(ClashRules.overlaps(at(8), at(20), at(10), at(12))).isTrue();
        assertThat(ClashRules.overlaps(at(10), at(12), at(8), at(20))).isTrue();
    }

    @Test
    void identicalWindowsClash() {
        assertThat(ClashRules.overlaps(at(8), at(18), at(8), at(18))).isTrue();
    }

    @Test
    void windowsThatOnlyTouchDoNotClash() {
        assertThat(ClashRules.overlaps(at(8), at(12), at(12), at(18))).isFalse();
        assertThat(ClashRules.overlaps(at(12), at(18), at(8), at(12))).isFalse();
    }

    @Test
    void separateWindowsDoNotClash() {
        assertThat(ClashRules.overlaps(at(8), at(10), at(14), at(18))).isFalse();
    }

    @Test
    void aMissingTimeNeverClashes() {
        assertThat(ClashRules.overlaps(null, at(18), at(8), at(20))).isFalse();
        assertThat(ClashRules.overlaps(at(8), null, at(8), at(20))).isFalse();
        assertThat(ClashRules.overlaps(at(8), at(18), null, at(20))).isFalse();
        assertThat(ClashRules.overlaps(at(8), at(18), at(8), null)).isFalse();
    }
}
