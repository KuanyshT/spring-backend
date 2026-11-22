package kz.kbtu.roombook.booking.app;

import kz.kbtu.roombook.booking.domain.Booking;
import kz.kbtu.roombook.booking.domain.BookingRepository;
import kz.kbtu.roombook.booking.domain.BookingStatus;
import kz.kbtu.roombook.booking.domain.RoomCatalog;
import kz.kbtu.roombook.booking.domain.TimeSlot;
import kz.kbtu.roombook.common.BookingConflictException;
import kz.kbtu.roombook.common.NotFoundException;
import kz.kbtu.roombook.notify.BookingNotifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
@Transactional
public class BookRoomService {

    private final RoomCatalog rooms;
    private final BookingRepository bookings;
    private final BookingNotifier notifier;
    private final Clock clock;

    public BookRoomService(RoomCatalog rooms, BookingRepository bookings, BookingNotifier notifier, Clock clock) {
        this.rooms = rooms;
        this.bookings = bookings;
        this.notifier = notifier;
        this.clock = clock;
    }

    public Booking book(BookRoomCommand cmd) {
        var room = rooms.lockForBooking(cmd.roomId())
                .orElseThrow(() -> new NotFoundException("Room " + cmd.roomId() + " not found"));
        var booking = Booking.confirm(room, cmd.organizer(), cmd.purpose(), cmd.slot(), cmd.attendees(), clock.instant());
        ensureFree(room.id(), cmd.slot());
        var saved = bookings.save(booking);
        notifier.confirmed(saved);
        return saved;
    }

    public Booking changeStatus(long id, BookingStatus status) {
        var booking = find(id);
        if (status == BookingStatus.CONFIRMED && !booking.isActive()) {
            ensureFree(booking.getRoom().id(), booking.getSlot());
        }
        booking.changeStatus(status);
        return bookings.save(booking);
    }

    public void delete(long id) {
        find(id);
        bookings.delete(id);
    }

    private Booking find(long id) {
        return bookings.findById(id).orElseThrow(() -> new NotFoundException("Booking " + id + " not found"));
    }

    private void ensureFree(long roomId, TimeSlot slot) {
        bookings.findOverlapping(roomId, slot).stream()
                .findFirst()
                .ifPresent(b -> {
                    throw new BookingConflictException(b.getId());
                });
    }
}
