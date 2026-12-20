package io.github.areeves.permitdesk.ai;

import io.github.areeves.permitdesk.ai.evals.Evaluation;
import io.github.areeves.permitdesk.common.CityProperties;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** Scores a real local model. Skipped unless asked for; run it with {@code evals/run.sh}. */
@EnabledIfSystemProperty(named = "evals.model", matches = ".+")
class EvaluationRun {

    @Test
    void scoreTheModel() throws Exception {
        var model = System.getProperty("evals.model");
        var url = System.getProperty("evals.url", "http://localhost:11434");
        var properties = new OllamaProperties(url, model, Duration.ofMinutes(10));
        var config = new OllamaAiConfig();
        var client =
                config.ollamaClient(properties, new CityProperties("Urithiru", ZoneOffset.UTC));
        // A Wednesday. Relative dates in the data set assume it.
        var clock = Clock.fixed(Instant.parse("2030-03-06T12:00:00Z"), ZoneOffset.UTC);

        var drafts = config.draftExtractor(client, clock);
        var certificates = config.certificateExtractor(client);
        Evaluation.run(
                model, drafts, certificates, path("evals.set"), path("evals.baseline"));
    }

    /** A file named by a system property, or null when the property is missing or empty. */
    private static Path path(String property) {
        var value = System.getProperty(property, "");
        return value.isBlank() ? null : Path.of(value);
    }
}
