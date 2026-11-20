package kz.kbtu.roombook.booking;

import java.time.Instant;
import java.util.UUID;

public record Booking(UUID id, Room room, int attendees, Instant createdAt) {
}
