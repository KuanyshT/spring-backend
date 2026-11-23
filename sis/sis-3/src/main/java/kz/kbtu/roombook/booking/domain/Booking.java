package kz.kbtu.roombook.booking.domain;

import kz.kbtu.roombook.common.BusinessRuleException;

import java.time.Duration;
import java.time.Instant;

public class Booking {

    private static final Duration MAX_DURATION = Duration.ofHours(12);

    private final Long id;
    private final RoomRef room;
    private final String organizer;
    private final String purpose;
    private final TimeSlot slot;
    private final int attendees;
    private BookingStatus status;
    private final Instant createdAt;

    public Booking(Long id, RoomRef room, String organizer, String purpose, TimeSlot slot,
                   int attendees, BookingStatus status, Instant createdAt) {
        this.id = id;
        this.room = room;
        this.organizer = organizer;
        this.purpose = purpose;
        this.slot = slot;
        this.attendees = attendees;
        this.status = status;
        this.createdAt = createdAt;
    }

    public static Booking confirm(RoomRef room, String organizer, String purpose, TimeSlot slot,
                                  int attendees, Instant now) {
        if (attendees > room.capacity()) {
            throw new BusinessRuleException("Room " + room.label() + " holds at most " + room.capacity() + " people");
        }
        if (Duration.between(slot.start(), slot.end()).compareTo(MAX_DURATION) > 0) {
            throw new BusinessRuleException("A booking may last at most 12 hours");
        }
        return new Booking(null, room, organizer, purpose, slot, attendees, BookingStatus.CONFIRMED, now);
    }

    public boolean isActive() {
        return status == BookingStatus.CONFIRMED;
    }

    public void changeStatus(BookingStatus status) {
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public RoomRef getRoom() {
        return room;
    }

    public String getOrganizer() {
        return organizer;
    }

    public String getPurpose() {
        return purpose;
    }

    public TimeSlot getSlot() {
        return slot;
    }

    public int getAttendees() {
        return attendees;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
