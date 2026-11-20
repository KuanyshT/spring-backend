package kz.kbtu.roombook.booking;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.LocalDateTime;

@Embeddable
public record TimeSlot(
        @Column(name = "starts_at", nullable = false) LocalDateTime start,
        @Column(name = "ends_at", nullable = false) LocalDateTime end) {

    public TimeSlot {
        if (start == null || end == null || !start.isBefore(end)) {
            throw new IllegalArgumentException("end must be after start");
        }
    }

    public boolean overlaps(TimeSlot other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }
}
