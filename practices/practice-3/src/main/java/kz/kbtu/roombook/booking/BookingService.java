package kz.kbtu.roombook.booking;

import kz.kbtu.roombook.notify.BookingNotifier;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.UUID;

@Service
public class BookingService {

    private final RoomRepository rooms;
    private final BookingNotifier notifier;
    private final Clock clock;

    public BookingService(RoomRepository rooms, BookingNotifier notifier, Clock clock) {
        this.rooms = rooms;
        this.notifier = notifier;
        this.clock = clock;
    }

    public Booking book(BookingRequest req) {
        var room = rooms.findByCode(req.roomCode())
                .orElseThrow(() -> new IllegalArgumentException("Room " + req.roomCode() + " not found"));
        if (req.attendees() > room.capacity()) {
            throw new IllegalArgumentException("Room " + room.code() + " holds at most " + room.capacity());
        }
        var booking = new Booking(UUID.randomUUID(), room, req.attendees(), clock.instant());
        notifier.confirmed(booking);
        return booking;
    }
}
