package kz.kbtu.roombook.room;

import kz.kbtu.roombook.booking.BookingRepository;
import kz.kbtu.roombook.common.DuplicateRoomException;
import kz.kbtu.roombook.common.NotFoundException;
import kz.kbtu.roombook.common.RoomInUseException;
import kz.kbtu.roombook.web.dto.CreateRoomRequest;
import kz.kbtu.roombook.web.dto.RoomFilter;
import kz.kbtu.roombook.web.dto.RoomResponse;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RoomService {

    private final RoomRepository rooms;
    private final BookingRepository bookings;

    public RoomService(RoomRepository rooms, BookingRepository bookings) {
        this.rooms = rooms;
        this.bookings = bookings;
    }

    public List<RoomResponse> list(RoomFilter filter) {
        return rooms.findAll().stream()
                .filter(r -> filter.building() == null || r.getBuilding().equalsIgnoreCase(filter.building()))
                .filter(r -> filter.minCapacity() == null || r.getCapacity() >= filter.minCapacity())
                .map(RoomResponse::from)
                .toList();
    }

    public RoomResponse get(long id) {
        return RoomResponse.from(find(id));
    }

    public RoomResponse create(CreateRoomRequest req) {
        ensureUnique(req.building(), req.number(), null);
        return RoomResponse.from(rooms.save(new Room(null, req.building(), req.number(), req.capacity())));
    }

    public RoomResponse update(long id, CreateRoomRequest req) {
        var room = find(id);
        ensureUnique(req.building(), req.number(), id);
        room.update(req.building(), req.number(), req.capacity());
        return RoomResponse.from(rooms.save(room));
    }

    public void delete(long id) {
        find(id);
        if (!bookings.findByRoomId(id).isEmpty()) {
            throw new RoomInUseException("Room " + id + " still has bookings");
        }
        rooms.deleteById(id);
    }

    private Room find(long id) {
        return rooms.findById(id).orElseThrow(() -> new NotFoundException("Room " + id + " not found"));
    }

    private void ensureUnique(String building, String number, Long selfId) {
        rooms.findByBuildingAndNumber(building, number)
                .filter(existing -> !existing.getId().equals(selfId))
                .ifPresent(existing -> {
                    throw new DuplicateRoomException("Room " + existing.label() + " already exists");
                });
    }
}
