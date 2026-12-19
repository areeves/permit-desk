package io.github.areeves.permitdesk.ai;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * One request for suggestions, as a coordinator sees it in the history. {@code description} is what
 * the applicant wrote and the model read. {@code accepted} holds what the application held for a
 * suggested field when the applicant checked it, so it can be compared with {@code suggestion}.
 * {@code unchecked} lists the fields still waiting for a check.
 */
record DraftRequestRecord(
        long id,
        String status,
        Instant requestedAt,
        String description,
        SuggestedForm suggestion,
        Map<String, Object> accepted,
        List<String> unchecked,
        AiCallRecord call) {}
