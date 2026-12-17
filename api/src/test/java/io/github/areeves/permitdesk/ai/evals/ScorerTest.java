package io.github.areeves.permitdesk.ai.evals;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.areeves.permitdesk.ai.CertificateDetails;
import io.github.areeves.permitdesk.ai.Extracted;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ScorerTest {

    private final Scorer scorer = new Scorer();
    private final EvalCase test =
            new EvalCase(
                    "case",
                    "text",
                    Map.of("insuredName", "Gull Park Friends", "coverageAmount", 50000),
                    List.of(new EvalCase.Defect("missing expiry", "validUntil")));

    @Test
    void anExactAnswerGetsFullMarks() {
        scorer.score(test, details("gull park  friends", "50000.00", null));

        assertThat(scorer.correct()).isEqualTo(4);
        assertThat(scorer.caught()).isEqualTo(1);
    }

    @Test
    void anInventedValueIsWrongAndMissesItsDefect() {
        scorer.score(test, details("Gull Park Friends", "50000", LocalDate.of(2030, 1, 1)));

        assertThat(scorer.correct()).isEqualTo(3);
        assertThat(scorer.caught()).isZero();
        assertThat(scorer.report("t")).contains("case, validUntil: expected null, got 2030-01-01");
    }

    @Test
    void valuesFoundAndValuesInventedAreCountedSeparately() {
        scorer.score(test, details("Someone Else", "50000", LocalDate.of(2030, 1, 1)));

        assertThat(scorer.present()).isEqualTo(2);
        assertThat(scorer.found()).isEqualTo(1);
        assertThat(scorer.absent()).isEqualTo(2);
        assertThat(scorer.invented()).isEqualTo(1);
    }

    @Test
    void aFailedCallGetsNoCreditForEmptyFields() {
        scorer.failed(test, CertificateDetails.class, new RuntimeException("timed out"));

        assertThat(scorer.fields()).isEqualTo(4);
        assertThat(scorer.correct()).isZero();
        assertThat(scorer.present()).isEqualTo(2);
        assertThat(scorer.absent()).isZero();
        assertThat(scorer.defects()).isEqualTo(1);
    }

    /** Catches a misspelled field name, which would otherwise score as a model error. */
    @ParameterizedTest
    @CsvSource({
        "drafts.json, io.github.areeves.permitdesk.ai.DraftSuggestion",
        "certificates.json, io.github.areeves.permitdesk.ai.CertificateDetails"
    })
    void theDataSetOnlyNamesRealFields(String file, Class<?> type) throws Exception {
        var components = Arrays.stream(type.getRecordComponents());
        var names = components.map(component -> component.getName()).toList();
        var cases = EvalCase.load(Path.of("../evals", file));

        assertThat(cases).isNotEmpty();
        assertThat(cases).extracting(EvalCase::id).doesNotHaveDuplicates();
        for (var each : cases) {
            assertThat(names).containsAll(each.expected().keySet());
            for (var defect : each.defects()) {
                assertThat(names).contains(defect.field());
            }
        }
    }

    private static CertificateDetails details(String name, String amount, LocalDate until) {
        var insured = new Extracted<>(name, null);
        var coverage = new Extracted<>(new BigDecimal(amount), null);
        var validUntil = until == null ? null : new Extracted<>(until, null);
        return new CertificateDetails(insured, coverage, null, validUntil);
    }
}
