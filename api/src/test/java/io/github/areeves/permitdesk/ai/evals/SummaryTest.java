package io.github.areeves.permitdesk.ai.evals;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.areeves.permitdesk.ai.CertificateDetails;
import io.github.areeves.permitdesk.ai.Extracted;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SummaryTest {

    private final Baseline baseline =
            new Baseline("m", new Baseline.Scores(70, 0), new Baseline.Scores(100, 10));
    private final Map<String, Object> expected =
            Map.of("insuredName", "Gull Park Friends", "coverageAmount", 1000000);
    private final EvalCase test = new EvalCase("case", "text", expected, List.of());
    private final Scorer drafts = new Scorer();
    private final Scorer certificates = new Scorer();

    @Test
    void scoresAreShownBesideTheBaseline() {
        certificates.score(test, details("Gull Park Friends"));

        var text = Summary.render("m", 12, drafts, certificates, baseline);

        assertThat(text)
                .contains("## Evaluation of m")
                .contains("Total time: 12 s")
                .contains("### Certificates (AI-2)")
                .contains("- Found when present: 100% (baseline 100%)")
                .contains("- Invented when absent (lower is better): 0% (baseline 10%)")
                .contains("- Failed calls: 0 of 1")
                .contains("- Misses: none");
    }

    @Test
    void aMissIsListedAndModelOutputCannotBreakOutOfItsLine() {
        certificates.score(test, details("Bad `name`\nwith a new line"));

        var text = Summary.render("m", 1, drafts, certificates, null);

        assertThat(text).contains("- Misses:\n  - `case, insuredName: expected Gull Park Friends,");
        assertThat(text).contains("got Bad 'name' with a new line`");
    }

    @Test
    void withoutABaselineOnlyTheScoresAreShown() {
        certificates.score(test, details("Gull Park Friends"));

        var text = Summary.render("m", 1, drafts, certificates, null);

        assertThat(text).contains("- Found when present: 100%\n").doesNotContain("baseline");
    }

    @Test
    void aBaselineForAnotherModelIsNamedAndNotShown() {
        var text = Summary.render("other", 1, drafts, certificates, baseline);

        assertThat(text)
                .contains("The baseline is for m, so it is not shown.")
                .doesNotContain("(baseline");
    }

    @Test
    void itNeverSaysPassOrFailOnTheScores() {
        var text = Summary.render("m", 1, drafts, certificates, baseline);

        assertThat(text).contains("Report only. Nothing here passes or fails.");
    }

    private static CertificateDetails details(String name) {
        var insured = new Extracted<>(name, null);
        var coverage = new Extracted<>(new BigDecimal("1000000"), null);
        return new CertificateDetails(insured, coverage, null, null);
    }
}
