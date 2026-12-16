package io.github.areeves.permitdesk.ai;

import io.github.areeves.permitdesk.application.EventType;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import tools.jackson.databind.JsonNode;

class OllamaDraftExtractor implements DraftExtractor {

    static final String PROMPT_VERSION = "draft-v1";

    private static final Map<String, Object> FIELDS = fields();

    private final OllamaClient client;
    private final Clock clock;

    OllamaDraftExtractor(OllamaClient client, Clock clock) {
        this.client = client;
        this.clock = clock;
    }

    @Override
    public AiResult<DraftSuggestion> extract(String description) {
        var result =
                client.call(
                        PROMPT_VERSION,
                        Map.of("today", LocalDate.now(clock).toString()),
                        description,
                        FIELDS);
        var output = result.value();
        var suggestion =
                new DraftSuggestion(
                        output.field("eventName", StructuredOutput::text),
                        output.field("eventType", v -> EventType.valueOf(StructuredOutput.text(v))),
                        output.field("venueName", StructuredOutput::text),
                        output.field("eventDate", v -> LocalDate.parse(StructuredOutput.text(v))),
                        output.field("expectedAttendance", OllamaDraftExtractor::attendance),
                        output.field("roadClosure", StructuredOutput::flag),
                        output.field("alcohol", StructuredOutput::flag),
                        output.field("foodVendors", StructuredOutput::flag),
                        output.field("amplifiedSound", StructuredOutput::flag),
                        output.field("tents", StructuredOutput::flag),
                        output.field("openFlame", StructuredOutput::flag));
        return new AiResult<>(suggestion, result.call());
    }

    private static Integer attendance(JsonNode value) {
        if (!value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() < 1) {
            throw new IllegalArgumentException("expected a positive whole number");
        }
        return value.intValue();
    }

    private static Map<String, Object> fields() {
        Map<String, Object> text = Map.of("type", "string");
        Map<String, Object> flag = Map.of("type", "boolean");
        var fields = new LinkedHashMap<String, Object>();
        fields.put("eventName", text);
        fields.put(
                "eventType",
                Map.of(
                        "type",
                        "string",
                        "enum",
                        Arrays.stream(EventType.values()).map(Enum::name).toList()));
        fields.put("venueName", text);
        fields.put("eventDate", Map.of("type", "string", "format", "date"));
        fields.put("expectedAttendance", Map.of("type", "integer", "minimum", 1));
        for (String name :
                new String[] {
                    "roadClosure", "alcohol", "foodVendors", "amplifiedSound", "tents", "openFlame"
                }) {
            fields.put(name, flag);
        }
        return fields;
    }
}
