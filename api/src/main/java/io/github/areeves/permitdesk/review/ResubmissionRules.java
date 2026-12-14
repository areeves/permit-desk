package io.github.areeves.permitdesk.review;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Which departments a resubmission affects, beyond the one that asked for changes. See
 * docs/architecture/workflow.md.
 */
final class ResubmissionRules {

    private ResubmissionRules() {}

    /** The details whose change can undo an approval. */
    record Details(
            Long venueId,
            Instant setupStart,
            Instant eventStart,
            Instant eventEnd,
            Instant teardownEnd,
            RoutingFacts facts) {}

    /** A new venue or new times affect every department. */
    static boolean venueOrTimesChanged(Details before, Details after) {
        return !Objects.equals(before.venueId(), after.venueId())
                || !Objects.equals(before.setupStart(), after.setupStart())
                || !Objects.equals(before.eventStart(), after.eventStart())
                || !Objects.equals(before.eventEnd(), after.eventEnd())
                || !Objects.equals(before.teardownEnd(), after.teardownEnd());
    }

    /** Departments whose reasons for reviewing are no longer what they were. */
    static Set<String> routingChanged(Details before, Details after) {
        Map<String, List<String>> was = RoutingRules.suggest(before.facts());
        Map<String, List<String>> is = RoutingRules.suggest(after.facts());
        Set<String> departments = new LinkedHashSet<>(was.keySet());
        departments.addAll(is.keySet());
        departments.removeIf(code -> Objects.equals(was.get(code), is.get(code)));
        return departments;
    }
}
