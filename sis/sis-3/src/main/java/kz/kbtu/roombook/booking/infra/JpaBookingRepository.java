package kz.kbtu.roombook.booking.infra;

import kz.kbtu.roombook.booking.domain.Booking;
import kz.kbtu.roombook.booking.domain.BookingRepository;
import kz.kbtu.roombook.booking.domain.TimeSlot;
import kz.kbtu.roombook.room.infra.RoomRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JpaBookingRepository implements BookingRepository {

    private final SpringDataBookings jpa;
    private final RoomRepository rooms;
    private final BookingEntityMapper mapper;

    public JpaBookingRepository(SpringDataBookings jpa, RoomRepository rooms, BookingEntityMapper mapper) {
        this.jpa = jpa;
        this.rooms = rooms;
        this.mapper = mapper;
    }

    @Override
    public Booking save(Booking booking) {
        var room = rooms.getReferenceById(booking.getRoom().id());
        return mapper.toDomain(jpa.save(mapper.toEntity(booking, room)));
    }

    @Override
    public Optional<Booking> findById(long id) {
        return jpa.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Booking> findOverlapping(long roomId, TimeSlot slot) {
        return jpa.findOverlapping(roomId, slot.start(), slot.end()).stream().map(mapper::toDomain).toList();
    }

    @Override
    public Page<Booking> findAll(Pageable pageable) {
        return jpa.findAllWithRoom(pageable).map(mapper::toDomain);
    }

    @Override
    public List<Booking> findByRoom(long roomId) {
        return jpa.findByRoomIdWithRoom(roomId).stream().map(mapper::toDomain).toList();
    }

    @Override
    public void delete(long id) {
        jpa.deleteById(id);
    }
}
