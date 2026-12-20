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
import java.util.Map;
import java.util.function.Function;
import tools.jackson.databind.json.JsonMapper;

/** Runs the data set through both extractors and writes reports. It never fails on a score. */
public final class Evaluation {

    private Evaluation() {}

    /**
     * @param caseSet a file listing the case ids to run, or null for every case
     * @param baseline a baseline file whose scores the Markdown summary shows beside the run's, or
     *     null for none
     */
    public static void run(
            String model,
            DraftExtractor drafts,
            CertificateExtractor certificates,
            Path caseSet,
            Path baseline)
            throws IOException {
        var cases = caseSet == null ? CaseSet.all() : CaseSet.load(caseSet);
        long start = System.nanoTime();
        // Drafts run first, so their first call is the one that may load the model.
        var draftTimings = new Timings(true);
        var certificateTimings = new Timings(false);
        var draftScores =
                section("drafts.json", cases, DraftSuggestion.class, drafts::extract, draftTimings);
        var certificateScores =
                section(
                        "certificates.json",
                        cases,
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
        var name = model.replaceAll("[^A-Za-z0-9.-]", "-");
        var dir = Path.of("target", "evals");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve(name + ".txt"), report);
        // Read by evals/record-baseline.sh.
        var scores =
                Map.of("drafts", draftScores.scores(), "certificates", certificateScores.scores());
        var json = JsonMapper.builder().build().writeValueAsString(scores);
        Files.writeString(dir.resolve(name + ".json"), json);

        var recorded = baseline == null ? null : Baseline.load(baseline);
        var summary =
                Summary.render(
                        model, took.toSeconds(), draftScores, certificateScores, recorded);
        Files.writeString(dir.resolve(name + ".md"), summary);
    }

    private static <T extends Record> Scorer section(
            String file,
            CaseSet cases,
            Class<T> type,
            Function<String, AiResult<T>> extract,
            Timings timings)
            throws IOException {
        var scorer = new Scorer();
        for (var test : cases.select(file, EvalCase.load(Path.of("../evals", file)))) {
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
