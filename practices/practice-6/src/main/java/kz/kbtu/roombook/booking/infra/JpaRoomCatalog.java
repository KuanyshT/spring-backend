package kz.kbtu.roombook.booking.infra;

import kz.kbtu.roombook.booking.domain.RoomCatalog;
import kz.kbtu.roombook.booking.domain.RoomRef;
import kz.kbtu.roombook.room.infra.RoomRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class JpaRoomCatalog implements RoomCatalog {

    private final RoomRepository rooms;
    private final BookingEntityMapper mapper;

    public JpaRoomCatalog(RoomRepository rooms, BookingEntityMapper mapper) {
        this.rooms = rooms;
        this.mapper = mapper;
    }

    @Override
    public Optional<RoomRef> lockForBooking(long roomId) {
        return rooms.findWithLockById(roomId).map(mapper::toRef);
    }

    @Override
    public Optional<RoomRef> find(long roomId) {
        return rooms.findById(roomId).map(mapper::toRef);
    }

    @Override
    public boolean exists(long roomId) {
        return rooms.existsById(roomId);
    }
}
