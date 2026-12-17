package io.github.areeves.permitdesk.ai.evals;

import io.github.areeves.permitdesk.ai.AiProviderException;
import io.github.areeves.permitdesk.ai.AiResult;
import io.github.areeves.permitdesk.ai.CertificateDetails;
import io.github.areeves.permitdesk.ai.CertificateExtractor;
import io.github.areeves.permitdesk.ai.DraftExtractor;
import io.github.areeves.permitdesk.ai.DraftSuggestion;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.function.Function;

/** Runs the whole data set through both extractors and writes a report. */
public final class Evaluation {

    private Evaluation() {}

    public static void run(String model, DraftExtractor drafts, CertificateExtractor certificates)
            throws IOException {
        long start = System.nanoTime();
        // Drafts run first, so their first call is the one that may load the model.
        var draftTimings = new Timings(true);
        var certificateTimings = new Timings(false);
        var draftScores =
                section("drafts.json", DraftSuggestion.class, drafts::extract, draftTimings);
        var certificateScores =
                section(
                        "certificates.json",
                        CertificateDetails.class,
                        certificates::extract,
                        certificateTimings);
        var took = Duration.ofNanos(System.nanoTime() - start);

        var report =
                "Model: %s%nTotal time: %d s%n%n%s%n%s"
                        .formatted(
                                model,
                                took.toSeconds(),
                                draftScores.report("Drafts (AI-1)") + draftTimings.report(),
                                certificateScores.report("Certificates (AI-2)")
                                        + certificateTimings.report());
        System.out.println(report);
        var file = Path.of("target", "evals", model.replaceAll("[^A-Za-z0-9.-]", "-") + ".txt");
        Files.createDirectories(file.getParent());
        Files.writeString(file, report);
    }

    private static <T extends Record> Scorer section(
            String file, Class<T> type, Function<String, AiResult<T>> extract, Timings timings)
            throws IOException {
        var scorer = new Scorer();
        for (var test : EvalCase.load(Path.of("../evals", file))) {
            long start = System.nanoTime();
            try {
                var result = extract.apply(test.text());
                timings.succeeded(result.call());
                scorer.score(test, result.value());
            } catch (AiProviderException e) {
                timings.failed(Duration.ofNanos(System.nanoTime() - start));
                scorer.failed(test, type, e);
            }
        }
        return scorer;
    }
}
