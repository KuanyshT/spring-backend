package kz.kbtu.roombook.booking.app;

import kz.kbtu.roombook.booking.domain.BlockedSlots;
import kz.kbtu.roombook.booking.domain.Booking;
import kz.kbtu.roombook.booking.domain.BookingRepository;
import kz.kbtu.roombook.booking.domain.RoomCatalog;
import kz.kbtu.roombook.booking.domain.Timetable;
import kz.kbtu.roombook.common.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class BookingQueryService {

    private final BookingRepository bookings;
    private final RoomCatalog rooms;
    private final Timetable timetable;

    public BookingQueryService(BookingRepository bookings, RoomCatalog rooms, Timetable timetable) {
        this.bookings = bookings;
        this.rooms = rooms;
        this.timetable = timetable;
    }

    public BlockedSlots blockedSlots(long roomId, LocalDate date) {
        var room = rooms.find(roomId).orElseThrow(() -> new NotFoundException("Room " + roomId + " not found"));
        return timetable.blockedSlots(room, date);
    }

    public Booking get(long id) {
        return bookings.findById(id).orElseThrow(() -> new NotFoundException("Booking " + id + " not found"));
    }

    public Page<Booking> list(Pageable pageable) {
        return bookings.findAll(pageable);
    }

    public List<Booking> forRoom(long roomId) {
        if (!rooms.exists(roomId)) {
            throw new NotFoundException("Room " + roomId + " not found");
        }
        return bookings.findByRoom(roomId);
    }
}
