package io.github.areeves.permitdesk.ai.evals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import tools.jackson.databind.json.JsonMapper;

/**
 * Recorded scores of one model on the CI set, as percentages. A run fails if a score is worse than
 * the baseline by more than {@code allowedDrop} percentage points.
 */
record Baseline(String model, int allowedDrop, Scores drafts, Scores certificates) {

    /**
     * @param found share of the values in the text that came back right (higher is better)
     * @param invented share of the empty fields that got a value anyway (lower is better)
     */
    record Scores(double found, double invented) {}

    static Baseline load(Path file) throws IOException {
        var json = JsonMapper.builder().build();
        return json.readValue(Files.readString(file), Baseline.class);
    }
}
