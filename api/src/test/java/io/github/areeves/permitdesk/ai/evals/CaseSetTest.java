package io.github.areeves.permitdesk.ai.evals;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CaseSetTest {

    private final List<EvalCase> cases =
            List.of(
                    new EvalCase("a", "text", Map.of(), List.of()),
                    new EvalCase("b", "text", Map.of(), List.of()));

    @Test
    void noSetKeepsEveryCase() {
        assertThat(CaseSet.all().select("drafts.json", cases)).isEqualTo(cases);
    }

    @Test
    void aSetKeepsOnlyTheListedCasesOfThatFile() {
        var set = new CaseSet(Map.of("drafts.json", List.of("b")));

        assertThat(set.select("drafts.json", cases)).extracting(EvalCase::id).containsExactly("b");
        assertThat(set.select("certificates.json", cases)).isEqualTo(cases);
    }

    @Test
    void aListedCaseThatDoesNotExistIsAnError() {
        var set = new CaseSet(Map.of("drafts.json", List.of("typo")));

        assertThatThrownBy(() -> set.select("drafts.json", cases))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("No case typo in drafts.json");
    }

    @Test
    void theCiSetListsOnlyCasesThatExist() throws IOException {
        var set = CaseSet.load(Path.of("../evals/ci-set.json"));

        for (var file : List.of("drafts.json", "certificates.json")) {
            var all = EvalCase.load(Path.of("../evals", file));
            var chosen = set.select(file, all);
            assertThat(chosen).isNotEmpty().hasSizeLessThan(all.size());
        }
    }

    @Test
    void theRecordedBaselineCanBeRead() throws IOException {
        var baseline = Baseline.load(Path.of("../evals/baseline.json"));

        assertThat(baseline.model()).isNotBlank();
        assertThat(baseline.drafts()).isNotNull();
        assertThat(baseline.certificates()).isNotNull();
    }
}
