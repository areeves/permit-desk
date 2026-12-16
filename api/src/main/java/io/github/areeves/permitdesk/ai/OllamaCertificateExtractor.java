package io.github.areeves.permitdesk.ai;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import tools.jackson.databind.JsonNode;

class OllamaCertificateExtractor implements CertificateExtractor {

    static final String PROMPT_VERSION = "certificate-v1";

    private static final Map<String, Object> FIELDS = fields();

    private final OllamaClient client;

    OllamaCertificateExtractor(OllamaClient client) {
        this.client = client;
    }

    @Override
    public AiResult<CertificateDetails> extract(String certificateText) {
        var result = client.call(PROMPT_VERSION, Map.of(), certificateText, FIELDS);
        var output = result.value();
        var details =
                new CertificateDetails(
                        output.field("insuredName", StructuredOutput::text),
                        output.field("coverageAmount", OllamaCertificateExtractor::amount),
                        output.field("validFrom", v -> LocalDate.parse(StructuredOutput.text(v))),
                        output.field("validUntil", v -> LocalDate.parse(StructuredOutput.text(v))));
        return new AiResult<>(details, result.call());
    }

    private static BigDecimal amount(JsonNode value) {
        if (!value.isNumber() || value.decimalValue().signum() < 0) {
            throw new IllegalArgumentException("expected a number that is not negative");
        }
        return value.decimalValue();
    }

    private static Map<String, Object> fields() {
        Map<String, Object> date = Map.of("type", "string", "format", "date");
        var fields = new LinkedHashMap<String, Object>();
        fields.put("insuredName", Map.of("type", "string"));
        fields.put("coverageAmount", Map.of("type", "number", "minimum", 0));
        fields.put("validFrom", date);
        fields.put("validUntil", date);
        return fields;
    }
}
