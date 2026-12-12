package io.github.areeves.permitdesk.application;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** What must be filled in before an application can be submitted. */
final class SubmissionCheck {

    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    private SubmissionCheck() {}

    /** Problems by field name; empty when the application is ready. */
    static Map<String, String> problems(Application a) {
        Map<String, String> problems = new LinkedHashMap<>();
        if (a.getEventName() == null) {
            problems.put("eventName", "Enter the event name.");
        }
        if (a.getEventType() == null) {
            problems.put("eventType", "Choose the type of event.");
        }
        if (a.getVenue() == null) {
            problems.put("venueId", "Choose a venue.");
        }
        if (a.getOrganizerName() == null) {
            problems.put("organizerName", "Enter the organizer's name.");
        }
        if (a.getOrganizerEmail() == null) {
            problems.put("organizerEmail", "Enter the organizer's email address.");
        } else if (!EMAIL.matcher(a.getOrganizerEmail()).matches()) {
            problems.put("organizerEmail", "Enter a valid email address.");
        }
        if (a.getExpectedAttendance() == null || a.getExpectedAttendance() < 1) {
            problems.put("expectedAttendance", "Enter how many people you expect.");
        }
        requireTime(problems, "setupStart", a.getSetupStart(), "Enter when setup starts.");
        requireTime(problems, "eventStart", a.getEventStart(), "Enter when the event starts.");
        requireTime(problems, "eventEnd", a.getEventEnd(), "Enter when the event ends.");
        requireTime(problems, "teardownEnd", a.getTeardownEnd(), "Enter when teardown ends.");

        if (a.getSetupStart() != null
                && a.getEventStart() != null
                && a.getEventStart().isBefore(a.getSetupStart())) {
            problems.put("eventStart", "The event cannot start before setup begins.");
        }
        if (a.getEventStart() != null
                && a.getEventEnd() != null
                && !a.getEventEnd().isAfter(a.getEventStart())) {
            problems.put("eventEnd", "The event must end after it starts.");
        }
        if (a.getEventEnd() != null
                && a.getTeardownEnd() != null
                && a.getTeardownEnd().isBefore(a.getEventEnd())) {
            problems.put("teardownEnd", "Teardown cannot end before the event does.");
        }
        return problems;
    }

    private static void requireTime(
            Map<String, String> problems, String field, Object value, String message) {
        if (value == null) {
            problems.put(field, message);
        }
    }
}
