package io.github.areeves.permitdesk.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SubmissionCheckTest {

    private static final Instant NOW = Instant.parse("2027-01-01T00:00:00Z");

    @Test
    void anEmptyDraftIsMissingEverything() {
        Map<String, String> problems = SubmissionCheck.problems(applicationWith(form("", "", 0)));

        assertThat(problems)
                .containsOnlyKeys(
                        "eventName",
                        "eventType",
                        "venueId",
                        "organizerName",
                        "organizerEmail",
                        "expectedAttendance",
                        "setupStart",
                        "eventStart",
                        "eventEnd",
                        "teardownEnd");
    }

    @Test
    void aFilledInDraftOnlyNeedsAVenue() {
        Map<String, String> problems =
                SubmissionCheck.problems(applicationWith(form("Fair", "pat@example.com", 200)));

        assertThat(problems).containsOnlyKeys("venueId");
    }

    @Test
    void rejectsABadEmailAddress() {
        Map<String, String> problems =
                SubmissionCheck.problems(applicationWith(form("Fair", "pat@", 200)));

        assertThat(problems).containsKey("organizerEmail");
    }

    @Test
    void rejectsTimesInTheWrongOrder() {
        var form =
                new ApplicationForm(
                        "Fair",
                        EventType.STREET_FAIR,
                        null,
                        "Pat",
                        "pat@example.com",
                        null,
                        Instant.parse("2027-06-01T10:00:00Z"),
                        Instant.parse("2027-06-01T09:00:00Z"),
                        Instant.parse("2027-06-01T09:00:00Z"),
                        Instant.parse("2027-06-01T08:00:00Z"),
                        100,
                        false,
                        false,
                        false,
                        false,
                        false,
                        false,
                        null);

        Map<String, String> problems = SubmissionCheck.problems(applicationWith(form));

        assertThat(problems).containsKeys("eventStart", "eventEnd", "teardownEnd");
    }

    private static Application applicationWith(ApplicationForm form) {
        Application application = new Application(null, NOW);
        application.apply(form, null, NOW);
        return application;
    }

    private static ApplicationForm form(String eventName, String email, int attendance) {
        boolean filled = !eventName.isEmpty();
        return new ApplicationForm(
                eventName,
                filled ? EventType.STREET_FAIR : null,
                null,
                filled ? "Pat Organizer" : "",
                email,
                null,
                filled ? Instant.parse("2027-06-01T08:00:00Z") : null,
                filled ? Instant.parse("2027-06-01T10:00:00Z") : null,
                filled ? Instant.parse("2027-06-01T16:00:00Z") : null,
                filled ? Instant.parse("2027-06-01T18:00:00Z") : null,
                attendance == 0 ? null : attendance,
                false,
                false,
                false,
                false,
                false,
                false,
                null);
    }
}
