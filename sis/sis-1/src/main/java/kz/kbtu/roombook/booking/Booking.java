package kz.kbtu.roombook.booking;

import kz.kbtu.roombook.room.Room;

import java.time.Instant;

public class Booking {

    private Long id;
    private final Room room;
    private final String organizer;
    private final String purpose;
    private final TimeSlot slot;
    private final int attendees;
    private BookingStatus status;
    private final Instant createdAt;

    public Booking(Long id, Room room, String organizer, String purpose, TimeSlot slot,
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

    public boolean isActive() {
        return status == BookingStatus.CONFIRMED;
    }

    public boolean conflictsWith(long roomId, TimeSlot other) {
        return isActive() && room.getId() == roomId && slot.overlaps(other);
    }

    public void changeStatus(BookingStatus status) {
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Room getRoom() {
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
