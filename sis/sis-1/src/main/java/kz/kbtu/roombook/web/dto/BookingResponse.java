package kz.kbtu.roombook.web.dto;

import kz.kbtu.roombook.booking.Booking;
import kz.kbtu.roombook.booking.BookingStatus;

import java.time.Instant;
import java.time.LocalDateTime;

public record BookingResponse(
        long id, long roomId, String roomLabel, String organizer, String purpose,
        LocalDateTime start, LocalDateTime end, int attendees, BookingStatus status, Instant createdAt) {

    public static BookingResponse from(Booking b) {
        return new BookingResponse(b.getId(), b.getRoom().getId(), b.getRoom().label(), b.getOrganizer(),
                b.getPurpose(), b.getSlot().start(), b.getSlot().end(), b.getAttendees(), b.getStatus(),
                b.getCreatedAt());
    }
}
