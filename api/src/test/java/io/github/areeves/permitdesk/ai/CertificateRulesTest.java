package io.github.areeves.permitdesk.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class CertificateRulesTest {

    private static final String ORGANIZER = "Riverside Arts Council";

    /** 18:00 on June 1 in New York, and 22:00 that day in UTC. */
    private static final Instant TEARDOWN_END = Instant.parse("2027-06-01T22:00:00Z");

    private static final ZoneId NEW_YORK = ZoneId.of("America/New_York");

    private static CertificateDetails certificate(String insured, String coverage, String until) {
        return new CertificateDetails(
                insured == null ? null : new Extracted<>(insured, null),
                coverage == null ? null : new Extracted<>(new BigDecimal(coverage), null),
                new Extracted<>(LocalDate.of(2027, 1, 1), null),
                until == null ? null : new Extracted<>(LocalDate.parse(until), null));
    }

    private static List<String> codes(List<CertificateFlag> flags) {
        return flags.stream().map(CertificateFlag::code).toList();
    }

    private static List<CertificateFlag> check(CertificateDetails details) {
        return CertificateRules.flags(details, ORGANIZER, TEARDOWN_END, ZoneOffset.UTC);
    }

    @Test
    void aCertificateThatMeetsEveryRuleHasNoFlags() {
        var flags = check(certificate(ORGANIZER, "1000000", "2027-12-31"));

        assertThat(flags).isEmpty();
    }

    @Test
    void aCertificateThatExpiresBeforeTeardownEndsIsFlagged() {
        var flags = check(certificate(ORGANIZER, "2000000", "2027-05-31"));

        assertThat(codes(flags)).containsExactly("EXPIRES_BEFORE_TEARDOWN");
        assertThat(flags.get(0).message()).contains("May 31, 2027").contains("June 1, 2027");
    }

    @Test
    void expiringOnTheDayTeardownEndsIsFine() {
        var flags = check(certificate(ORGANIZER, "2000000", "2027-06-01"));

        assertThat(flags).isEmpty();
    }

    @Test
    void theDayTeardownEndsFollowsTheCityTimeZone() {
        // 02:00 UTC on June 2 is still the evening of June 1 in New York.
        Instant lateEvening = Instant.parse("2027-06-02T02:00:00Z");
        var details = certificate(ORGANIZER, "2000000", "2027-06-01");

        var inNewYork = CertificateRules.flags(details, ORGANIZER, lateEvening, NEW_YORK);
        var inUtc = CertificateRules.flags(details, ORGANIZER, lateEvening, ZoneOffset.UTC);

        assertThat(inNewYork).isEmpty();
        assertThat(codes(inUtc)).containsExactly("EXPIRES_BEFORE_TEARDOWN");
    }

    @Test
    void aDifferentInsuredNameIsFlaggedWithBothNames() {
        var flags = check(certificate("Harbor Lights LLC", "2000000", "2027-12-31"));

        assertThat(codes(flags)).containsExactly("DIFFERENT_ORGANIZER");
        assertThat(flags.get(0).message()).contains("Harbor Lights LLC").contains(ORGANIZER);
    }

    @Test
    void caseAccentsPunctuationAndCompanyWordsDoNotMakeANameDifferent() {
        assertThat(CertificateRules.sameName("RIVERSIDE ARTS COUNCIL, INC.", ORGANIZER)).isTrue();
        assertThat(CertificateRules.sameName("The Riverside Arts Council", ORGANIZER)).isTrue();
        assertThat(CertificateRules.sameName("Caf\u00e9 Bleu LLC", "cafe bleu")).isTrue();
        assertThat(CertificateRules.sameName("Smith & Sons", "Smith and Sons")).isTrue();
    }

    @Test
    void aNameThatOnlySharesSomeWordsIsDifferent() {
        assertThat(CertificateRules.sameName("Riverside Arts", ORGANIZER)).isFalse();
    }

    @Test
    void coverageBelowTheMinimumIsFlagged() {
        var flags = check(certificate(ORGANIZER, "500000", "2027-12-31"));

        assertThat(codes(flags)).containsExactly("COVERAGE_BELOW_MINIMUM");
        assertThat(flags.get(0).message()).contains("$500,000").contains("$1,000,000");
    }

    @Test
    void coverageOfExactlyTheMinimumIsEnough() {
        var flags = check(certificate(ORGANIZER, "1000000.00", "2027-12-31"));

        assertThat(flags).isEmpty();
    }

    @Test
    void everyProblemIsReportedInAFixedOrder() {
        var flags = check(certificate("Harbor Lights LLC", "500000", "2027-05-31"));

        assertThat(codes(flags))
                .containsExactly(
                        "EXPIRES_BEFORE_TEARDOWN", "DIFFERENT_ORGANIZER", "COVERAGE_BELOW_MINIMUM");
    }

    @Test
    void aValueTheModelCouldNotFindIsFlaggedForAPersonToCheck() {
        var flags = check(certificate(null, null, null));

        assertThat(codes(flags))
                .containsExactly("EXPIRY_NOT_FOUND", "INSURED_NOT_FOUND", "COVERAGE_NOT_FOUND");
    }

    @Test
    void aDraftWithoutAnOrganizerOrTeardownTimeIsNotComparedYet() {
        var details = certificate("Harbor Lights LLC", "2000000", "2020-01-01");

        var flags = CertificateRules.flags(details, " ", null, ZoneOffset.UTC);

        assertThat(flags).isEmpty();
    }
}
