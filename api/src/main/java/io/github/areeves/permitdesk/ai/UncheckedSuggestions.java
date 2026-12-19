package io.github.areeves.permitdesk.ai;

import io.github.areeves.permitdesk.application.SubmissionBlocker;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Holds back a submission while a suggested value has not been checked by a person. */
@Component
class UncheckedSuggestions implements SubmissionBlocker {

    private static final Map<String, String> NAMES =
            Map.of(
                    "eventName", "event name",
                    "eventType", "type of event",
                    "venueId", "venue",
                    "expectedAttendance", "expected attendance",
                    "roadClosure", "answer for closing a road",
                    "alcohol", "answer for serving alcohol",
                    "foodVendors", "answer for food vendors",
                    "amplifiedSound", "answer for amplified sound",
                    "tents", "answer for tents or canopies",
                    "openFlame", "answer for open flame");

    private final DraftSuggestionRepository jobs;

    UncheckedSuggestions(DraftSuggestionRepository jobs) {
        this.jobs = jobs;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, String> problems(long applicationId) {
        Map<String, String> problems = new LinkedHashMap<>();
        List<String> unchecked =
                jobs.findFirstByApplicationIdOrderByIdDesc(applicationId)
                        .map(DraftSuggestionJob::getUnchecked)
                        .orElseGet(List::of);
        for (String field : unchecked) {
            problems.put("suggestions." + field, "Check the suggested " + NAMES.get(field) + ".");
        }
        return problems;
    }
}
