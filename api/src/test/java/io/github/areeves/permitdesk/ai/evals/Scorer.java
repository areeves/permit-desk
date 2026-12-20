package io.github.areeves.permitdesk.ai.evals;

import io.github.areeves.permitdesk.ai.Extracted;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Compares what an extractor returned with a case's known answers, and keeps the totals. */
class Scorer {

    private int fields;
    private int correct;
    private int present;
    private int found;
    private int absent;
    private int invented;
    private int defects;
    private int caught;
    private int calls;
    private int failures;
    private final List<String> misses = new ArrayList<>();

    /** Scores one answer. {@code result} is a record whose components are all Extracted. */
    void score(EvalCase test, Record result) {
        calls++;
        var wrong = new ArrayList<String>();
        for (RecordComponent field : result.getClass().getRecordComponents()) {
            fields++;
            Object expected = test.expected().get(field.getName());
            Object actual = read(field, result);
            count(expected, actual);
            if (matches(expected, actual)) {
                correct++;
                continue;
            }
            wrong.add(field.getName());
            misses.add(describe(test, field.getName(), expected, actual));
        }
        for (var defect : test.defects()) {
            defects++;
            if (!wrong.contains(defect.field())) {
                caught++;
            }
        }
    }

    /** A call that produced nothing usable gets no credit, including for empty fields. */
    void failed(EvalCase test, Class<? extends Record> type, Exception e) {
        calls++;
        failures++;
        fields += type.getRecordComponents().length;
        present += test.expected().size();
        defects += test.defects().size();
        misses.add(test.id() + ": call failed (" + e.getMessage() + ")");
    }

    private void count(Object expected, Object actual) {
        if (expected == null) {
            absent++;
            invented += actual == null ? 0 : 1;
            return;
        }
        present++;
        found += matches(expected, actual) ? 1 : 0;
    }

    int present() {
        return present;
    }

    int found() {
        return found;
    }

    int absent() {
        return absent;
    }

    int invented() {
        return invented;
    }

    int correct() {
        return correct;
    }

    int fields() {
        return fields;
    }

    int caught() {
        return caught;
    }

    int defects() {
        return defects;
    }

    int calls() {
        return calls;
    }

    int failures() {
        return failures;
    }

    List<String> misses() {
        return List.copyOf(misses);
    }

    /** The two scores that a report highlights, as percentages. */
    Baseline.Scores scores() {
        return new Baseline.Scores(percent(found, present), percent(invented, absent));
    }

    String report(String title) {
        var out = new StringBuilder(title).append('\n');
        out.append(line("Found when present", found, present));
        out.append(line("Invented when absent", invented, absent));
        out.append(line("Fields right overall", correct, fields));
        out.append(line("Defects caught", caught, defects));
        out.append("- Failed calls: ").append(failures).append(" of ").append(calls).append('\n');
        for (String miss : misses) {
            out.append("- Miss: ").append(miss).append('\n');
        }
        return out.toString();
    }

    private static String line(String label, int part, int whole) {
        double percent = percent(part, whole);
        return String.format(Locale.ROOT, "- %s: %d of %d (%.0f%%)%n", label, part, whole, percent);
    }

    private static double percent(int part, int whole) {
        return whole == 0 ? 0 : 100.0 * part / whole;
    }

    private static String describe(EvalCase test, String field, Object expected, Object actual) {
        return "%s, %s: expected %s, got %s".formatted(test.id(), field, expected, actual);
    }

    private static Object read(RecordComponent field, Record result) {
        try {
            var accessor = field.getAccessor();
            accessor.setAccessible(true);
            var extracted = (Extracted<?>) accessor.invoke(result);
            return extracted == null ? null : extracted.value();
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean matches(Object expected, Object actual) {
        if (expected == null || actual == null) {
            return expected == actual;
        }
        if (actual instanceof BigDecimal number) {
            return number.compareTo(new BigDecimal(expected.toString())) == 0;
        }
        return normalize(expected).equals(normalize(actual));
    }

    private static String normalize(Object value) {
        return value.toString().strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
