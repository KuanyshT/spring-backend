package kz.kbtu.roombook.booking;

import kz.kbtu.roombook.common.BookingConflictException;
import kz.kbtu.roombook.common.BusinessRuleException;
import kz.kbtu.roombook.common.NotFoundException;
import kz.kbtu.roombook.notify.BookingNotifier;
import kz.kbtu.roombook.room.RoomRepository;
import kz.kbtu.roombook.web.dto.BookingResponse;
import kz.kbtu.roombook.web.dto.CreateBookingRequest;
import kz.kbtu.roombook.web.dto.UpdateBookingStatusRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

@Service
@Transactional(readOnly = true)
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

    public Page<BookingResponse> list(Pageable pageable) {
        return bookings.findAllWithRoom(pageable).map(BookingResponse::from);
    }

    public List<BookingResponse> listForRoom(long roomId) {
        if (!rooms.existsById(roomId)) {
            throw new NotFoundException("Room " + roomId + " not found");
        }
        return bookings.findByRoomIdOrderBySlotStart(roomId).stream().map(BookingResponse::from).toList();
    }

    public BookingResponse get(long id) {
        return BookingResponse.from(find(id));
    }

    @Transactional
    public BookingResponse create(CreateBookingRequest req) {
        var room = rooms.findWithLockById(req.roomId())
                .orElseThrow(() -> new NotFoundException("Room " + req.roomId() + " not found"));
        if (!room.canHost(req.attendees())) {
            throw new BusinessRuleException("Room " + room.label() + " holds at most " + room.getCapacity() + " people");
        }
        var slot = new TimeSlot(req.start(), req.end());
        ensureFree(req.roomId(), slot);
        var booking = bookings.save(new Booking(room, req.organizer(), req.purpose(), slot,
                req.attendees(), BookingStatus.CONFIRMED, clock.instant()));
        notifier.confirmed(booking);
        return BookingResponse.from(booking);
    }

    @Transactional
    public BookingResponse updateStatus(long id, UpdateBookingStatusRequest req) {
        var booking = find(id);
        if (req.status() == BookingStatus.CONFIRMED && !booking.isActive()) {
            ensureFree(booking.getRoom().getId(), booking.getSlot());
        }
        booking.changeStatus(req.status());
        return BookingResponse.from(booking);
    }

    @Transactional
    public void delete(long id) {
        bookings.delete(find(id));
    }

    private Booking find(long id) {
        return bookings.findById(id).orElseThrow(() -> new NotFoundException("Booking " + id + " not found"));
    }

    private void ensureFree(long roomId, TimeSlot slot) {
        bookings.findOverlapping(roomId, slot.start(), slot.end()).stream()
                .findFirst()
                .ifPresent(b -> {
                    throw new BookingConflictException(b.getId());
                });
    }
}
