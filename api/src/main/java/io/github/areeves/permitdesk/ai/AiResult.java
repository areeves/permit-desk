package io.github.areeves.permitdesk.ai;

import java.util.Objects;

/** What a provider returned, with what is recorded about the call. */
public record AiResult<T>(T value, AiCall call) {

    public AiResult {
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(call, "call");
    }
}
