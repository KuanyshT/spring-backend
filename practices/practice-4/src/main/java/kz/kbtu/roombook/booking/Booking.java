package kz.kbtu.roombook.booking;

import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import kz.kbtu.roombook.room.Room;

import java.time.Instant;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "bookings_seq")
    @SequenceGenerator(name = "bookings_seq", sequenceName = "bookings_seq", allocationSize = 50)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id")
    private Room room;

    private String organizer;
    private String purpose;

    @Embedded
    private TimeSlot slot;

    private int attendees;

    @Enumerated(EnumType.STRING)
    private BookingStatus status;

    private Instant createdAt;

    protected Booking() {
    }

    public Booking(Room room, String organizer, String purpose, TimeSlot slot,
                   int attendees, BookingStatus status, Instant createdAt) {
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

    public void changeStatus(BookingStatus status) {
        this.status = status;
    }

    public Long getId() {
        return id;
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
