package kz.kbtu.roombook.booking.infra;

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
import kz.kbtu.roombook.booking.domain.BookingStatus;
import kz.kbtu.roombook.room.infra.RoomEntity;

import java.time.Instant;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
public class BookingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "bookings_seq")
    @SequenceGenerator(name = "bookings_seq", sequenceName = "bookings_seq", allocationSize = 50)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id")
    private RoomEntity room;

    private String organizer;
    private String purpose;
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;
    private int attendees;

    @Enumerated(EnumType.STRING)
    private BookingStatus status;

    private Instant createdAt;

    protected BookingEntity() {
    }

    public BookingEntity(Long id, RoomEntity room, String organizer, String purpose, LocalDateTime startsAt,
                         LocalDateTime endsAt, int attendees, BookingStatus status, Instant createdAt) {
        this.id = id;
        this.room = room;
        this.organizer = organizer;
        this.purpose = purpose;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.attendees = attendees;
        this.status = status;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public RoomEntity getRoom() {
        return room;
    }

    public String getOrganizer() {
        return organizer;
    }

    public String getPurpose() {
        return purpose;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }

    public LocalDateTime getEndsAt() {
        return endsAt;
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
