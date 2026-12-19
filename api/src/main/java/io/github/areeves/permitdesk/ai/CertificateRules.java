package io.github.areeves.permitdesk.ai;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Compares what a certificate says with what the application says. Plain code, not a prompt: the
 * model only reads the values. A flag is a warning, never a reason to refuse anything.
 */
final class CertificateRules {

    /** The liability limit every certificate must meet, whatever the event. */
    static final BigDecimal MINIMUM_COVERAGE = new BigDecimal("1000000");

    private static final Set<String> COMPANY_WORDS =
            Set.of(
                    "the",
                    "inc",
                    "incorporated",
                    "llc",
                    "ltd",
                    "corp",
                    "corporation",
                    "co",
                    "company");
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern NOT_ALPHANUMERIC = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final DateTimeFormatter DAY =
            DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(Locale.US);

    private CertificateRules() {}

    /**
     * @param organizerName the organizer on the application, possibly blank while it is a draft
     * @param teardownEnd when teardown ends, or null while it is a draft
     * @param zone where the city's days begin and end
     */
    static List<CertificateFlag> flags(
            CertificateDetails details, String organizerName, Instant teardownEnd, ZoneId zone) {
        List<CertificateFlag> flags = new ArrayList<>();
        expiry(details.validUntil(), teardownEnd, zone).ifPresent(flags::add);
        organizer(details.insuredName(), organizerName).ifPresent(flags::add);
        coverage(details.coverageAmount()).ifPresent(flags::add);
        return flags;
    }

    private static Optional<CertificateFlag> expiry(
            Extracted<LocalDate> validUntil, Instant teardownEnd, ZoneId zone) {
        if (validUntil == null) {
            return notFound("EXPIRY_NOT_FOUND", "the expiry date");
        }
        if (teardownEnd == null) {
            return Optional.empty();
        }
        LocalDate teardownDay = teardownEnd.atZone(zone).toLocalDate();
        if (!validUntil.value().isBefore(teardownDay)) {
            return Optional.empty();
        }
        String message =
                "The certificate expires on %s, before teardown ends on %s."
                        .formatted(DAY.format(validUntil.value()), DAY.format(teardownDay));
        return Optional.of(new CertificateFlag("EXPIRES_BEFORE_TEARDOWN", message));
    }

    private static Optional<CertificateFlag> organizer(
            Extracted<String> insured, String organizerName) {
        if (insured == null) {
            return notFound("INSURED_NOT_FOUND", "the insured name");
        }
        if (organizerName == null || organizerName.isBlank()) {
            return Optional.empty();
        }
        if (sameName(insured.value(), organizerName)) {
            return Optional.empty();
        }
        String message =
                "The certificate insures \u201c%s\u201d, but the organizer is \u201c%s\u201d."
                        .formatted(insured.value(), organizerName.strip());
        return Optional.of(new CertificateFlag("DIFFERENT_ORGANIZER", message));
    }

    private static Optional<CertificateFlag> coverage(Extracted<BigDecimal> coverage) {
        if (coverage == null) {
            return notFound("COVERAGE_NOT_FOUND", "the coverage amount");
        }
        if (coverage.value().compareTo(MINIMUM_COVERAGE) >= 0) {
            return Optional.empty();
        }
        String message =
                "Coverage is %s, less than the %s required."
                        .formatted(dollars(coverage.value()), dollars(MINIMUM_COVERAGE));
        return Optional.of(new CertificateFlag("COVERAGE_BELOW_MINIMUM", message));
    }

    private static Optional<CertificateFlag> notFound(String code, String what) {
        String message = "Could not find %s on the certificate. Check it by hand.".formatted(what);
        return Optional.of(new CertificateFlag(code, message));
    }

    private static String dollars(BigDecimal amount) {
        NumberFormat format = NumberFormat.getCurrencyInstance(Locale.US);
        format.setMaximumFractionDigits(2);
        format.setMinimumFractionDigits(0);
        return format.format(amount);
    }

    /** Equal once case, accents, punctuation and words like "Inc" and "LLC" are set aside. */
    static boolean sameName(String first, String second) {
        return normalize(first).equals(normalize(second));
    }

    private static String normalize(String name) {
        String plain =
                MARKS.matcher(Normalizer.normalize(name, Normalizer.Form.NFKD)).replaceAll("");
        String lower = plain.toLowerCase(Locale.ROOT).replace("&", " and ");
        String spaced = NOT_ALPHANUMERIC.matcher(lower).replaceAll(" ");
        List<String> words = new ArrayList<>(List.of(spaced.strip().split(" ")));
        words.removeIf(COMPANY_WORDS::contains);
        return String.join(" ", words);
    }
}
