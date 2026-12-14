package io.github.areeves.permitdesk.review;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Which departments should look at an application, and why. See docs/features/review-workflow.md. */
final class RoutingRules {

    static final int LARGE_EVENT_ATTENDANCE = 500;

    private RoutingRules() {}

    /** Department code to the reasons it was suggested. Empty when no rule applies. */
    static Map<String, List<String>> suggest(RoutingFacts facts) {
        Map<String, List<String>> suggestions = new LinkedHashMap<>();
        if (facts.roadClosure()) {
            add(suggestions, "POLICE", "Closes a road");
            add(suggestions, "TRANSPORTATION", "Closes a road");
        }
        if (facts.expectedAttendance() != null
                && facts.expectedAttendance() >= LARGE_EVENT_ATTENDANCE) {
            add(
                    suggestions,
                    "POLICE",
                    "Expects " + LARGE_EVENT_ATTENDANCE + " people or more");
        }
        if (facts.tents()) {
            add(suggestions, "FIRE", "Uses tents or canopies");
        }
        if (facts.openFlame()) {
            add(suggestions, "FIRE", "Uses open flame");
        }
        if (facts.alcohol()) {
            add(suggestions, "POLICE", "Serves alcohol");
        }
        if (facts.foodVendors()) {
            add(suggestions, "HEALTH", "Has food vendors");
        }
        if (facts.venuePark()) {
            add(suggestions, "PARKS", "Held in a park");
        }
        return suggestions;
    }

    private static void add(Map<String, List<String>> suggestions, String department, String why) {
        suggestions.computeIfAbsent(department, key -> new ArrayList<>()).add(why);
    }
}
