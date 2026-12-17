package io.github.areeves.permitdesk.ai;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

class OllamaCertificateExtractor implements CertificateExtractor {

    static final String PROMPT_VERSION = "certificate-v2";

    /**
     * The shape the model is asked for. Spring AI builds the JSON schema from it, and the model
     * answers in schema order, so the field most likely to be present comes first.
     */
    @JsonPropertyOrder({"insuredName", "coverageAmount", "validFrom", "validUntil"})
    record Output(
            Field<String> insuredName,
            Field<BigDecimal> coverageAmount,
            Field<LocalDate> validFrom,
            Field<LocalDate> validUntil) {}

    private final OllamaClient client;

    OllamaCertificateExtractor(OllamaClient client) {
        this.client = client;
    }

    @Override
    public AiResult<CertificateDetails> extract(String certificateText) {
        var result = client.call(PROMPT_VERSION, Map.of(), certificateText, Output.class);
        var out = result.value();
        var details =
                new CertificateDetails(
                        Field.readText(out.insuredName(), certificateText),
                        Field.read(out.coverageAmount(), certificateText, n -> n.signum() >= 0),
                        Field.read(out.validFrom(), certificateText),
                        Field.read(out.validUntil(), certificateText));
        return new AiResult<>(details, result.call());
    }
}
