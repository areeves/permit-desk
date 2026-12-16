package io.github.areeves.permitdesk.ai;

import java.util.function.Predicate;

/** One value as the model returns it, before it has been checked. */
record Field<T>(T value, String source) {

    /** Checks the value and turns it into an {@link Extracted}. A null field stays null. */
    static <T> Extracted<T> read(Field<T> field, String input, Predicate<T> valid) {
        if (field == null) {
            return null;
        }
        if (field.value == null || !valid.test(field.value)) {
            throw new AiProviderException("Ollama output did not validate: " + field, null);
        }
        // A passage that is not in the input was made up, so it is not shown as a source.
        boolean found =
                field.source != null && !field.source.isBlank() && input.contains(field.source);
        return new Extracted<>(field.value, found ? field.source : null);
    }

    static <T> Extracted<T> read(Field<T> field, String input) {
        return read(field, input, value -> true);
    }

    static Extracted<String> readText(Field<String> field, String input) {
        var read = read(field, input, value -> !value.isBlank());
        return read == null ? null : new Extracted<>(read.value().strip(), read.source());
    }

    @Override
    public String toString() {
        // Values come from untrusted documents, so they stay out of exception messages and logs.
        return "invalid value";
    }
}
