package io.github.areeves.permitdesk.review;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * A reviewer's decision. {@code revision} is the revision of the application the reviewer was
 * looking at.
 */
record DecisionRequest(
        @NotNull ReviewDecision decision,
        @Size(max = 2000) String comment,
        @NotNull Integer revision) {}
