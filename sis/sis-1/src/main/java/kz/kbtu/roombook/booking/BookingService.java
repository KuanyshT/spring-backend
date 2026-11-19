package kz.kbtu.roombook.booking;

import kz.kbtu.roombook.common.BookingConflictException;
import kz.kbtu.roombook.common.BusinessRuleException;
import kz.kbtu.roombook.common.NotFoundException;
import kz.kbtu.roombook.notify.BookingNotifier;
import kz.kbtu.roombook.room.RoomRepository;
import kz.kbtu.roombook.web.dto.BookingResponse;
import kz.kbtu.roombook.web.dto.CreateBookingRequest;
import kz.kbtu.roombook.web.dto.UpdateBookingStatusRequest;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;

@Service
public class BookingService {

    private final RoomRepository rooms;
    private final BookingRepository bookings;
    private final BookingNotifier notifier;
    private final Clock clock;

    public BookingService(RoomRepository rooms, BookingRepository bookings, BookingNotifier notifier, Clock clock) {
        this.rooms = rooms;
        this.bookings = bookings;
        this.notifier = notifier;
        this.clock = clock;
    }

    public List<BookingResponse> list() {
        return bookings.findAll().stream().map(BookingResponse::from).toList();
    }

    public List<BookingResponse> listForRoom(long roomId) {
        rooms.findById(roomId).orElseThrow(() -> new NotFoundException("Room " + roomId + " not found"));
        return bookings.findByRoomId(roomId).stream().map(BookingResponse::from).toList();
    }

    public BookingResponse get(long id) {
        return BookingResponse.from(find(id));
    }

    public synchronized BookingResponse create(CreateBookingRequest req) {
        var room = rooms.findById(req.roomId())
                .orElseThrow(() -> new NotFoundException("Room " + req.roomId() + " not found"));
        if (!room.canHost(req.attendees())) {
            throw new BusinessRuleException("Room " + room.label() + " holds at most " + room.getCapacity() + " people");
        }
        var slot = new TimeSlot(req.start(), req.end());
        ensureFree(room.getId(), slot, null);
        var booking = bookings.save(new Booking(null, room, req.organizer(), req.purpose(), slot,
                req.attendees(), BookingStatus.CONFIRMED, clock.instant()));
        notifier.confirmed(booking);
        return BookingResponse.from(booking);
    }

    public synchronized BookingResponse updateStatus(long id, UpdateBookingStatusRequest req) {
        var booking = find(id);
        if (req.status() == BookingStatus.CONFIRMED && !booking.isActive()) {
            ensureFree(booking.getRoom().getId(), booking.getSlot(), id);
        }
        booking.changeStatus(req.status());
        return BookingResponse.from(bookings.save(booking));
    }

    public void delete(long id) {
        find(id);
        bookings.deleteById(id);
    }

    private Booking find(long id) {
        return bookings.findById(id).orElseThrow(() -> new NotFoundException("Booking " + id + " not found"));
    }

    private void ensureFree(long roomId, TimeSlot slot, Long selfId) {
        bookings.findByRoomId(roomId).stream()
                .filter(b -> !b.getId().equals(selfId))
                .filter(b -> b.conflictsWith(roomId, slot))
                .findFirst()
                .ifPresent(b -> {
                    throw new BookingConflictException(b.getId());
                });
    }
}
