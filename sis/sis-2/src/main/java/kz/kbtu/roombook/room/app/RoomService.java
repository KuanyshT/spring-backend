package kz.kbtu.roombook.room.app;

import kz.kbtu.roombook.common.DuplicateRoomException;
import kz.kbtu.roombook.common.NotFoundException;
import kz.kbtu.roombook.common.RoomInUseException;
import kz.kbtu.roombook.room.infra.RoomEntity;
import kz.kbtu.roombook.room.infra.RoomRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RoomService {

    private final RoomRepository rooms;

    public RoomService(RoomRepository rooms) {
        this.rooms = rooms;
    }

    public Page<RoomEntity> list(RoomFilter filter, Pageable pageable) {
        if (filter.building() != null && filter.minCapacity() != null) {
            return rooms.findByBuildingIgnoreCaseAndCapacityGreaterThanEqual(filter.building(), filter.minCapacity(), pageable);
        }
        if (filter.building() != null) {
            return rooms.findByBuildingIgnoreCase(filter.building(), pageable);
        }
        if (filter.minCapacity() != null) {
            return rooms.findByCapacityGreaterThanEqual(filter.minCapacity(), pageable);
        }
        return rooms.findAll(pageable);
    }

    public RoomEntity get(long id) {
        return rooms.findById(id).orElseThrow(() -> new NotFoundException("Room " + id + " not found"));
    }

    @Transactional
    public RoomEntity create(RoomCommand cmd) {
        ensureUnique(cmd.building(), cmd.number(), null);
        return rooms.save(new RoomEntity(cmd.building(), cmd.number(), cmd.capacity()));
    }

    @Transactional
    public RoomEntity update(long id, RoomCommand cmd) {
        var room = get(id);
        ensureUnique(cmd.building(), cmd.number(), id);
        room.update(cmd.building(), cmd.number(), cmd.capacity());
        return room;
    }

    @Transactional
    public void delete(long id) {
        var room = get(id);
        if (rooms.hasBookings(id)) {
            throw new RoomInUseException("Room " + id + " still has bookings");
        }
        rooms.delete(room);
    }

    private void ensureUnique(String building, String number, Long selfId) {
        rooms.findByBuildingIgnoreCaseAndNumberIgnoreCase(building, number)
                .filter(existing -> !existing.getId().equals(selfId))
                .ifPresent(existing -> {
                    throw new DuplicateRoomException("Room " + existing.label() + " already exists");
                });
    }
}
