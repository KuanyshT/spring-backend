package kz.kbtu.roombook.booking.web.dto;

import kz.kbtu.roombook.booking.domain.BookingStatus;

import java.time.Instant;
import java.time.LocalDateTime;

public record BookingResponse(
        long id, long roomId, String roomLabel, String organizer, String purpose,
        LocalDateTime start, LocalDateTime end, int attendees, BookingStatus status, Instant createdAt) {
}
