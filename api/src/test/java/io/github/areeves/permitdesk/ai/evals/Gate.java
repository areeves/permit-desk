package io.github.areeves.permitdesk.ai.evals;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Compares a run with the baseline. Drafts and certificates are judged separately. */
final class Gate {

    private Gate() {}

    /** Returns one message per score that is worse than allowed. Empty means the run passes. */
    static List<String> failures(
            Baseline baseline, String model, Baseline.Scores drafts, Baseline.Scores certificates) {
        var failures = new ArrayList<String>();
        if (!baseline.model().equals(model)) {
            failures.add(
                    "The baseline is for %s, but the run used %s."
                            .formatted(baseline.model(), model));
            return failures;
        }
        compare("Drafts", baseline.drafts(), drafts, baseline.allowedDrop(), failures);
        compare(
                "Certificates",
                baseline.certificates(),
                certificates,
                baseline.allowedDrop(),
                failures);
        return failures;
    }

    private static void compare(
            String kind,
            Baseline.Scores baseline,
            Baseline.Scores run,
            int allowedDrop,
            List<String> failures) {
        if (run.found() < baseline.found() - allowedDrop) {
            failures.add(
                    message(kind, "found when present", run.found(), baseline.found(), allowedDrop)
                            + " lower");
        }
        if (run.invented() > baseline.invented() + allowedDrop) {
            failures.add(
                    message(
                                    kind,
                                    "invented when absent",
                                    run.invented(),
                                    baseline.invented(),
                                    allowedDrop)
                            + " higher");
        }
    }

    private static String message(
            String kind, String score, double run, double baseline, int allowedDrop) {
        return String.format(
                Locale.ROOT,
                "%s, %s: %.0f%% against a baseline of %.0f%%, more than %d points",
                kind,
                score,
                run,
                baseline,
                allowedDrop);
    }
}
