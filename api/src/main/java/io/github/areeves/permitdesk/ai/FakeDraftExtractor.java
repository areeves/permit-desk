package io.github.areeves.permitdesk.ai;

import io.github.areeves.permitdesk.application.EventType;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;

/** Always suggests the same street fair, whatever the description says. */
class FakeDraftExtractor implements DraftExtractor {

    @Override
    public AiResult<DraftSuggestion> extract(String description, ZoneId zone) {
        var suggestion =
                new DraftSuggestion(
                        canned("Harvest Street Fair"),
                        canned(EventType.STREET_FAIR),
                        null,
                        canned(LocalDate.of(2030, 9, 14)),
                        canned(400),
                        canned(true),
                        null,
                        canned(true),
                        canned(true),
                        canned(true),
                        null);
        return new AiResult<>(suggestion, new AiCall("fake", "fake-v1", Duration.ZERO, 0, 0));
    }

    private static <T> Extracted<T> canned(T value) {
        return new Extracted<>(value, null);
    }
}
