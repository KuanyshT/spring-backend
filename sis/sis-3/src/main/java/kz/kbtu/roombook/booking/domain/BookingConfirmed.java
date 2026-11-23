package kz.kbtu.roombook.booking.domain;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

public record BookingConfirmed(
        UUID eventId,
        Instant occurredAt,
        int schemaVersion,
        long bookingId,
        long roomId,
        String roomLabel,
        String organizer,
        String purpose,
        LocalDateTime start,
        LocalDateTime end,
        int attendees) {

    public static final int SCHEMA_VERSION = 1;

    public static BookingConfirmed of(Booking b, UUID eventId, Instant now) {
        return new BookingConfirmed(eventId, now, SCHEMA_VERSION, b.getId(), b.getRoom().id(), b.getRoom().label(),
                b.getOrganizer(), b.getPurpose(), b.getSlot().start(), b.getSlot().end(), b.getAttendees());
    }
}
