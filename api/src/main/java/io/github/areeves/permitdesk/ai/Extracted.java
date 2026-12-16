package io.github.areeves.permitdesk.ai;

import java.util.Objects;

/**
 * One value a model proposed.
 *
 * @param source the passage the value came from, or null when the provider cannot say
 */
public record Extracted<T>(T value, String source) {

    public Extracted {
        Objects.requireNonNull(value, "value");
    }
}
