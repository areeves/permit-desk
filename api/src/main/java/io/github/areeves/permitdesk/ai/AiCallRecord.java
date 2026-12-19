package io.github.areeves.permitdesk.ai;

/** What was recorded about one model call, as a coordinator sees it. */
record AiCallRecord(
        String model,
        String promptVersion,
        Long latencyMs,
        Integer inputTokens,
        Integer outputTokens) {}
