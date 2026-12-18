package io.github.areeves.permitdesk.ai;

import java.util.List;

/** Where an application's suggestions stand. {@code status} is NONE before the first request. */
record DraftSuggestionView(
        String status, Long id, SuggestedForm suggestion, List<String> unchecked) {

    static DraftSuggestionView none() {
        return new DraftSuggestionView("NONE", null, null, List.of());
    }
}
