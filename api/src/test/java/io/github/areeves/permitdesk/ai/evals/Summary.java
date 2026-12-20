package io.github.areeves.permitdesk.ai.evals;

import java.util.Locale;

/**
 * Renders the scores of a run as Markdown, for the job summary page of a CI run. It is plain text
 * and lists, so that a screen reader reads it as it is.
 */
final class Summary {

    private Summary() {}

    /**
     * @param baseline the recorded scores to show beside the run's, or null for none
     */
    static String render(
            String model, long seconds, Scorer drafts, Scorer certificates, Baseline baseline) {
        var out = new StringBuilder();
        out.append("## Evaluation of ").append(model).append("\n\n");
        out.append("Report only. Nothing here passes or fails.\n\n");
        var shown = baseline;
        if (baseline != null && !baseline.model().equals(model)) {
            var other = baseline.model();
            out.append("The baseline is for %s, so it is not shown.%n%n".formatted(other));
            shown = null;
        }
        out.append("Total time: %d s%n%n".formatted(seconds));
        var draftBaseline = shown == null ? null : shown.drafts();
        var certificateBaseline = shown == null ? null : shown.certificates();
        section(out, "Drafts (AI-1)", drafts, draftBaseline);
        section(out, "Certificates (AI-2)", certificates, certificateBaseline);
        return out.toString();
    }

    private static void section(
            StringBuilder out, String title, Scorer scorer, Baseline.Scores baseline) {
        var scores = scorer.scores();
        var baseFound = baseline == null ? null : baseline.found();
        var baseInvented = baseline == null ? null : baseline.invented();
        out.append("### ").append(title).append("\n\n");
        out.append(line("Found when present", scores.found(), baseFound));
        out.append(line("Invented when absent (lower is better)", scores.invented(), baseInvented));
        out.append("- Failed calls: %d of %d%n".formatted(scorer.failures(), scorer.calls()));
        misses(out, scorer);
        out.append('\n');
    }

    private static void misses(StringBuilder out, Scorer scorer) {
        if (scorer.misses().isEmpty()) {
            out.append("- Misses: none\n");
            return;
        }
        out.append("- Misses:\n");
        for (var miss : scorer.misses()) {
            out.append("  - `").append(plain(miss)).append("`\n");
        }
    }

    private static String line(String label, double score, Double baseline) {
        var text = String.format(Locale.ROOT, "- %s: %.0f%%", label, score);
        if (baseline != null) {
            text += String.format(Locale.ROOT, " (baseline %.0f%%)", baseline);
        }
        return text + "\n";
    }

    /** Model output goes inside inline code, so it must not break out of it or the line. */
    private static String plain(String text) {
        return text.replace('`', '\'').replaceAll("\\s+", " ");
    }
}
