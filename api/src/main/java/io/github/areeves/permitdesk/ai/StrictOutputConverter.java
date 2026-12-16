package io.github.areeves.permitdesk.ai;

import java.util.List;
import java.util.Map;
import org.springframework.ai.converter.BeanOutputConverter;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.cfg.EnumFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Spring AI's converter with two changes: every top-level field may be null, so the model can say
 * that it does not know, and output is refused where Jackson would otherwise fill in or coerce it.
 */
class StrictOutputConverter<T> extends BeanOutputConverter<T> {

    private static final JsonMapper JSON =
            JsonMapper.builder()
                    .enable(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
                    .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
                    .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
                    .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
                    .enable(EnumFeature.FAIL_ON_NUMBERS_FOR_ENUMS)
                    .build();

    StrictOutputConverter(Class<T> type) {
        super(type, JSON);
    }

    @Override
    protected String generateSchema() {
        ObjectNode schema = (ObjectNode) JSON.readTree(super.generateSchema());
        ObjectNode properties = (ObjectNode) schema.get("properties");
        for (String name : List.copyOf(properties.propertyNames())) {
            var anyOf = JSON.createObjectNode();
            anyOf.putArray("anyOf")
                    .add(JSON.valueToTree(Map.of("type", "null")))
                    .add(properties.get(name));
            properties.set(name, anyOf);
        }
        return JSON.writeValueAsString(schema);
    }
}
