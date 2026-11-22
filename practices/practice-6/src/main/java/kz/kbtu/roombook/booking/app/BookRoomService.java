package kz.kbtu.roombook.booking.app;

import kz.kbtu.roombook.booking.domain.Booking;
import kz.kbtu.roombook.booking.domain.BookingRepository;
import kz.kbtu.roombook.booking.domain.BookingStatus;
import kz.kbtu.roombook.booking.domain.RoomCatalog;
import kz.kbtu.roombook.booking.domain.RoomRef;
import kz.kbtu.roombook.booking.domain.TimeSlot;
import kz.kbtu.roombook.booking.domain.Timetable;
import kz.kbtu.roombook.common.BookingConflictException;
import kz.kbtu.roombook.common.NotFoundException;
import kz.kbtu.roombook.common.TimetableConflictException;
import kz.kbtu.roombook.notify.BookingNotifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
@Transactional
public class BookRoomService {

    private static final Logger log = LoggerFactory.getLogger(BookRoomService.class);

    private final RoomCatalog rooms;
    private final BookingRepository bookings;
    private final BookingNotifier notifier;
    private final Timetable timetable;
    private final Clock clock;

    public BookRoomService(RoomCatalog rooms, BookingRepository bookings, BookingNotifier notifier,
                           Timetable timetable, Clock clock) {
        this.rooms = rooms;
        this.bookings = bookings;
        this.notifier = notifier;
        this.timetable = timetable;
        this.clock = clock;
    }

    public Booking book(BookRoomCommand cmd) {
        var room = rooms.lockForBooking(cmd.roomId())
                .orElseThrow(() -> new NotFoundException("Room " + cmd.roomId() + " not found"));
        var booking = Booking.confirm(room, cmd.organizer(), cmd.purpose(), cmd.slot(), cmd.attendees(), clock.instant());
        ensureNotBlockedByTimetable(room, cmd.slot());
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

    private void ensureNotBlockedByTimetable(RoomRef room, TimeSlot slot) {
        for (var date = slot.start().toLocalDate(); !date.isAfter(slot.end().toLocalDate()); date = date.plusDays(1)) {
            var blocked = timetable.blockedSlots(room, date);
            if (blocked.fromFallback()) {
                log.warn("Timetable unavailable, booking room {} on {} without the timetable check", room.label(), date);
                continue;
            }
            blocked.slots().stream()
                    .filter(b -> b.slot().overlaps(slot))
                    .findFirst()
                    .ifPresent(b -> {
                        throw new TimetableConflictException(b.reason());
                    });
        }
    }

    private void ensureFree(long roomId, TimeSlot slot) {
        bookings.findOverlapping(roomId, slot).stream()
                .findFirst()
                .ifPresent(b -> {
                    throw new BookingConflictException(b.getId());
                });
    }
}
