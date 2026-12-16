package io.github.areeves.permitdesk.ai;

import io.github.areeves.permitdesk.application.EventType;
import java.time.LocalDate;

/** Suggested form values. A null field is one the provider could not tell. */
public record DraftSuggestion(
        Extracted<String> eventName,
        Extracted<EventType> eventType,
        Extracted<String> venueName,
        Extracted<LocalDate> eventDate,
        Extracted<Integer> expectedAttendance,
        Extracted<Boolean> roadClosure,
        Extracted<Boolean> alcohol,
        Extracted<Boolean> foodVendors,
        Extracted<Boolean> amplifiedSound,
        Extracted<Boolean> tents,
        Extracted<Boolean> openFlame) {}
