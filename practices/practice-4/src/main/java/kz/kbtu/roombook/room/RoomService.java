package kz.kbtu.roombook.room;

import kz.kbtu.roombook.booking.BookingRepository;
import kz.kbtu.roombook.common.DuplicateRoomException;
import kz.kbtu.roombook.common.NotFoundException;
import kz.kbtu.roombook.common.RoomInUseException;
import kz.kbtu.roombook.web.dto.CreateRoomRequest;
import kz.kbtu.roombook.web.dto.RoomFilter;
import kz.kbtu.roombook.web.dto.RoomResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RoomService {

    private final RoomRepository rooms;
    private final BookingRepository bookings;

    public RoomService(RoomRepository rooms, BookingRepository bookings) {
        this.rooms = rooms;
        this.bookings = bookings;
    }

    public Page<RoomResponse> list(RoomFilter filter, Pageable pageable) {
        Page<Room> page;
        if (filter.building() != null && filter.minCapacity() != null) {
            page = rooms.findByBuildingIgnoreCaseAndCapacityGreaterThanEqual(filter.building(), filter.minCapacity(), pageable);
        } else if (filter.building() != null) {
            page = rooms.findByBuildingIgnoreCase(filter.building(), pageable);
        } else if (filter.minCapacity() != null) {
            page = rooms.findByCapacityGreaterThanEqual(filter.minCapacity(), pageable);
        } else {
            page = rooms.findAll(pageable);
        }
        return page.map(RoomResponse::from);
    }

    public RoomResponse get(long id) {
        return RoomResponse.from(find(id));
    }

    @Transactional
    public RoomResponse create(CreateRoomRequest req) {
        ensureUnique(req.building(), req.number(), null);
        return RoomResponse.from(rooms.save(new Room(req.building(), req.number(), req.capacity())));
    }

    @Transactional
    public RoomResponse update(long id, CreateRoomRequest req) {
        var room = find(id);
        ensureUnique(req.building(), req.number(), id);
        room.update(req.building(), req.number(), req.capacity());
        return RoomResponse.from(room);
    }

    @Transactional
    public void delete(long id) {
        var room = find(id);
        if (bookings.existsByRoomId(id)) {
            throw new RoomInUseException("Room " + id + " still has bookings");
        }
        rooms.delete(room);
    }

    private Room find(long id) {
        return rooms.findById(id).orElseThrow(() -> new NotFoundException("Room " + id + " not found"));
    }

    private void ensureUnique(String building, String number, Long selfId) {
        rooms.findByBuildingIgnoreCaseAndNumberIgnoreCase(building, number)
                .filter(existing -> !existing.getId().equals(selfId))
                .ifPresent(existing -> {
                    throw new DuplicateRoomException("Room " + existing.label() + " already exists");
                });
    }
}
