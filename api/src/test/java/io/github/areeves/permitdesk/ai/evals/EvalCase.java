package io.github.areeves.permitdesk.ai.evals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * One synthetic input with its known answers.
 *
 * @param expected the right value per field. A field that is left out should come back empty.
 * @param defects traps planted in the text, each caught only if its field comes back right
 */
record EvalCase(String id, String text, Map<String, Object> expected, List<Defect> defects) {

    record Defect(String name, String field) {}

    static List<EvalCase> load(Path file) throws IOException {
        var json = JsonMapper.builder().build();
        return json.readValue(Files.readString(file), new TypeReference<List<EvalCase>>() {});
    }
}
