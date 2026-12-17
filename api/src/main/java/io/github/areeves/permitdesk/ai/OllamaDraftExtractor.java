package io.github.areeves.permitdesk.ai;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.github.areeves.permitdesk.application.EventType;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;

class OllamaDraftExtractor implements DraftExtractor {

    static final String PROMPT_VERSION = "draft-v2";

    /**
     * The shape the model is asked for. Spring AI builds the JSON schema from it, and the model
     * answers in schema order. The order matters: a small model that starts with fields which are
     * usually null tends to answer null for all of them, so the likeliest fields come first.
     */
    @JsonPropertyOrder({
        "eventName",
        "eventType",
        "venueName",
        "eventDate",
        "expectedAttendance",
        "roadClosure",
        "alcohol",
        "foodVendors",
        "amplifiedSound",
        "tents",
        "openFlame"
    })
    record Output(
            Field<String> eventName,
            Field<EventType> eventType,
            Field<String> venueName,
            Field<LocalDate> eventDate,
            Field<Integer> expectedAttendance,
            Field<Boolean> roadClosure,
            Field<Boolean> alcohol,
            Field<Boolean> foodVendors,
            Field<Boolean> amplifiedSound,
            Field<Boolean> tents,
            Field<Boolean> openFlame) {}

    private final OllamaClient client;
    private final Clock clock;

    OllamaDraftExtractor(OllamaClient client, Clock clock) {
        this.client = client;
        this.clock = clock;
    }

    @Override
    public AiResult<DraftSuggestion> extract(String description, ZoneId zone) {
        var result =
                client.call(
                        PROMPT_VERSION,
                        Map.of("today", LocalDate.now(clock.withZone(zone)).toString()),
                        description,
                        Output.class);
        var out = result.value();
        var suggestion =
                new DraftSuggestion(
                        Field.readText(out.eventName(), description),
                        Field.read(out.eventType(), description),
                        Field.readText(out.venueName(), description),
                        Field.read(out.eventDate(), description),
                        Field.read(out.expectedAttendance(), description, n -> n > 0),
                        Field.read(out.roadClosure(), description),
                        Field.read(out.alcohol(), description),
                        Field.read(out.foodVendors(), description),
                        Field.read(out.amplifiedSound(), description),
                        Field.read(out.tents(), description),
                        Field.read(out.openFlame(), description));
        return new AiResult<>(suggestion, result.call());
    }
}
