package io.github.areeves.permitdesk.ai;

import java.time.Duration;

/** Metadata recorded for every provider call. */
public record AiCall(
        String model, String promptVersion, Duration latency, int inputTokens, int outputTokens) {}
