package io.github.areeves.permitdesk.venue;

import java.time.Instant;

/**
 * When two bookings of the same venue clash. Plain Java, no database. See
 * docs/features/review-workflow.md.
 */
public final class ClashRules {

    private ClashRules() {}

    /**
     * Whether two setup-to-teardown windows overlap. Windows that only touch, one ending when the
     * next begins, do not. A window with a missing time never clashes.
     */
    public static boolean overlaps(Instant startA, Instant endA, Instant startB, Instant endB) {
        if (startA == null || endA == null || startB == null || endB == null) {
            return false;
        }
        return startA.isBefore(endB) && startB.isBefore(endA);
    }
}
