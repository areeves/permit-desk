package io.github.areeves.permitdesk.application;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * Every editable detail. Empty means not filled in yet; a missing flag counts as false. {@code version} is only used when
 * updating, and must match the version last read.
 */
record ApplicationForm(
        @Size(max = 200) String eventName,
        EventType eventType,
        Long venueId,
        @Size(max = 200) String organizerName,
        @Size(max = 254) String organizerEmail,
        @Size(max = 50) String organizerPhone,
        Instant setupStart,
        Instant eventStart,
        Instant eventEnd,
        Instant teardownEnd,
        @PositiveOrZero @Max(1_000_000) Integer expectedAttendance,
        Boolean roadClosure,
        Boolean alcohol,
        Boolean foodVendors,
        Boolean amplifiedSound,
        Boolean tents,
        Boolean openFlame,
        Long version) {}
