package io.github.areeves.permitdesk.ai;

import io.github.areeves.permitdesk.application.ApplicationView;
import io.github.areeves.permitdesk.application.EventType;
import io.github.areeves.permitdesk.venue.Venue;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * A model's suggestion in the terms of the application form: the venue is matched to the list the
 * form offers. The date and an unmatched venue name are shown to the applicant and never filled in.
 */
record SuggestedForm(
        Extracted<String> eventName,
        Extracted<EventType> eventType,
        Extracted<Long> venueId,
        Extracted<String> unmatchedVenue,
        Extracted<LocalDate> eventDate,
        Extracted<Integer> expectedAttendance,
        Extracted<Boolean> roadClosure,
        Extracted<Boolean> alcohol,
        Extracted<Boolean> foodVendors,
        Extracted<Boolean> amplifiedSound,
        Extracted<Boolean> tents,
        Extracted<Boolean> openFlame) {

    static SuggestedForm from(DraftSuggestion suggestion, List<Venue> venues) {
        Extracted<Long> venueId = match(suggestion.venueName(), venues);
        Extracted<String> unmatched = venueId == null ? suggestion.venueName() : null;
        return new SuggestedForm(
                suggestion.eventName(),
                suggestion.eventType(),
                venueId,
                unmatched,
                suggestion.eventDate(),
                suggestion.expectedAttendance(),
                suggestion.roadClosure(),
                suggestion.alcohol(),
                suggestion.foodVendors(),
                suggestion.amplifiedSound(),
                suggestion.tents(),
                suggestion.openFlame());
    }

    /** The form fields where accepting the suggestion would change what is saved. */
    List<String> differencesFrom(ApplicationView saved) {
        List<String> fields = new ArrayList<>();
        add(fields, "eventName", eventName, saved.eventName());
        add(fields, "eventType", eventType, saved.eventType());
        add(fields, "venueId", venueId, saved.venueId());
        add(fields, "expectedAttendance", expectedAttendance, saved.expectedAttendance());
        add(fields, "roadClosure", roadClosure, saved.roadClosure());
        add(fields, "alcohol", alcohol, saved.alcohol());
        add(fields, "foodVendors", foodVendors, saved.foodVendors());
        add(fields, "amplifiedSound", amplifiedSound, saved.amplifiedSound());
        add(fields, "tents", tents, saved.tents());
        add(fields, "openFlame", openFlame, saved.openFlame());
        return fields;
    }

    /** What the application holds for each of the named form fields, by field name. */
    static Map<String, Object> savedValues(ApplicationView saved, Collection<String> fields) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (String field : fields) {
            values.put(field, savedValue(saved, field));
        }
        return values;
    }

    private static Object savedValue(ApplicationView saved, String field) {
        return switch (field) {
            case "eventName" -> saved.eventName();
            case "eventType" -> saved.eventType();
            case "venueId" -> saved.venueId();
            case "expectedAttendance" -> saved.expectedAttendance();
            case "roadClosure" -> saved.roadClosure();
            case "alcohol" -> saved.alcohol();
            case "foodVendors" -> saved.foodVendors();
            case "amplifiedSound" -> saved.amplifiedSound();
            case "tents" -> saved.tents();
            case "openFlame" -> saved.openFlame();
            default -> throw new IllegalArgumentException("Not a suggested field: " + field);
        };
    }

    private static void add(
            List<String> fields, String name, Extracted<?> suggested, Object saved) {
        if (suggested != null && !Objects.equals(suggested.value(), saved)) {
            fields.add(name);
        }
    }

    private static Extracted<Long> match(Extracted<String> name, List<Venue> venues) {
        if (name == null) {
            return null;
        }
        String wanted = normalize(name.value());
        for (Venue venue : venues) {
            if (normalize(venue.getName()).equals(wanted)) {
                return new Extracted<>(venue.getId(), name.source());
            }
        }
        return null;
    }

    private static String normalize(String name) {
        return name.strip().toLowerCase(Locale.ROOT).replaceFirst("^the\\s+", "");
    }
}
