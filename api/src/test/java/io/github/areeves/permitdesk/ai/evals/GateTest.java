package io.github.areeves.permitdesk.ai.evals;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GateTest {

    private final Baseline baseline =
            new Baseline(
                    "m",
                    10,
                    new Baseline.Scores(80, 20),
                    new Baseline.Scores(90, 0));

    @Test
    void aRunAtTheBaselinePasses() {
        var failures = Gate.failures(baseline, "m", baseline.drafts(), baseline.certificates());

        assertThat(failures).isEmpty();
    }

    @Test
    void aDropOfExactlyTheAllowedPointsPasses() {
        var drafts = new Baseline.Scores(70, 30);
        var certificates = new Baseline.Scores(80, 10);

        assertThat(Gate.failures(baseline, "m", drafts, certificates)).isEmpty();
    }

    @Test
    void fewerValuesFoundThanAllowedFails() {
        var drafts = new Baseline.Scores(69, 20);

        var failures = Gate.failures(baseline, "m", drafts, baseline.certificates());

        assertThat(failures).hasSize(1);
        assertThat(failures.getFirst())
                .contains("Drafts, found when present: 69% against a baseline of 80%");
    }

    @Test
    void moreInventedValuesThanAllowedFails() {
        var certificates = new Baseline.Scores(90, 11);

        var failures = Gate.failures(baseline, "m", baseline.drafts(), certificates);

        assertThat(failures).hasSize(1);
        assertThat(failures.getFirst())
                .contains("Certificates, invented when absent: 11% against a baseline of 0%");
    }

    @Test
    void betterScoresAndEachKindAreJudgedSeparately() {
        var drafts = new Baseline.Scores(100, 0);
        var certificates = new Baseline.Scores(50, 50);

        var failures = Gate.failures(baseline, "m", drafts, certificates);

        assertThat(failures).hasSize(2);
        assertThat(failures).allMatch(message -> message.startsWith("Certificates"));
    }

    @Test
    void aBaselineForAnotherModelIsNotUsed() {
        var failures = Gate.failures(baseline, "other", baseline.drafts(), baseline.certificates());

        assertThat(failures).containsExactly("The baseline is for m, but the run used other.");
    }
}
