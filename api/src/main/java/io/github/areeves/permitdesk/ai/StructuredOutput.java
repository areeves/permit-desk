package io.github.areeves.permitdesk.ai;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Model output that has been checked against the schema it was asked for. Ollama is given the
 * schema too, but nothing is trusted until it has passed through here.
 */
final class StructuredOutput {

    private static final JsonMapper JSON =
            JsonMapper.builder().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build();

    private final JsonNode root;
    private final String input;

    private StructuredOutput(JsonNode root, String input) {
        this.root = root;
        this.input = input;
    }

    /**
     * @param fields field name to the JSON schema of its value
     */
    static Map<String, Object> schema(Map<String, Object> fields) {
        var properties = new LinkedHashMap<String, Object>();
        fields.forEach(
                (name, value) ->
                        properties.put(
                                name,
                                Map.of(
                                        "anyOf",
                                        List.of(
                                                Map.of("type", "null"),
                                                Map.of(
                                                        "type", "object",
                                                        "properties",
                                                                Map.of(
                                                                        "value", value,
                                                                        "source",
                                                                                Map.of(
                                                                                        "type",
                                                                                        "string")),
                                                        "required", List.of("value", "source"))))));
        return Map.of(
                "type", "object",
                "properties", properties,
                "required", List.copyOf(fields.keySet()));
    }

    static StructuredOutput parse(String text, Map<String, Object> fields, String input) {
        JsonNode root;
        try {
            root = JSON.readTree(text);
        } catch (JacksonException e) {
            throw invalid("not JSON", e);
        }
        if (root == null || !root.isObject()) {
            throw invalid("not a JSON object", null);
        }
        for (String name : fields.keySet()) {
            if (!root.has(name)) {
                throw invalid("missing " + name, null);
            }
        }
        return new StructuredOutput(root, input);
    }

    <T> Extracted<T> field(String name, ValueReader<T> reader) {
        JsonNode node = root.get(name);
        if (node.isNull()) {
            return null;
        }
        JsonNode value = node.get("value");
        if (!node.isObject() || value == null || value.isNull()) {
            throw invalid(name + " has no value", null);
        }
        T read;
        try {
            read = reader.read(value);
        } catch (RuntimeException e) {
            throw invalid(name + " is not valid", e);
        }
        // A passage that is not in the input was made up, so it is not shown as a source.
        JsonNode source = node.get("source");
        String passage = source != null && source.isString() ? source.stringValue() : null;
        if (passage != null && (passage.isBlank() || !input.contains(passage))) {
            passage = null;
        }
        return new Extracted<>(read, passage);
    }

    private static AiProviderException invalid(String why, Throwable cause) {
        return new AiProviderException("Ollama output did not validate: " + why, cause);
    }

    interface ValueReader<T> {
        T read(JsonNode value);
    }

    static String text(JsonNode value) {
        if (!value.isString() || value.stringValue().isBlank()) {
            throw new IllegalArgumentException("expected text");
        }
        return value.stringValue().strip();
    }

    static Boolean flag(JsonNode value) {
        if (!value.isBoolean()) {
            throw new IllegalArgumentException("expected true or false");
        }
        return value.booleanValue();
    }
}
