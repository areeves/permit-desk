package io.github.areeves.permitdesk.ai.evals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Which cases of each data file to run. The small set that CI uses lists case ids per file; no set
 * means every case.
 */
record CaseSet(Map<String, List<String>> ids) {

    static CaseSet all() {
        return new CaseSet(Map.of());
    }

    static CaseSet load(Path file) throws IOException {
        var json = JsonMapper.builder().build();
        var ids =
                json.readValue(
                        Files.readString(file), new TypeReference<Map<String, List<String>>>() {});
        return new CaseSet(ids);
    }

    /** Keeps the listed cases of {@code file}. A listed id that does not exist is an error. */
    List<EvalCase> select(String file, List<EvalCase> cases) {
        var wanted = ids.get(file);
        if (wanted == null) {
            return cases;
        }
        var known = cases.stream().map(EvalCase::id).toList();
        for (var id : wanted) {
            if (!known.contains(id)) {
                throw new IllegalArgumentException("No case " + id + " in " + file);
            }
        }
        return cases.stream().filter(test -> wanted.contains(test.id())).toList();
    }
}
