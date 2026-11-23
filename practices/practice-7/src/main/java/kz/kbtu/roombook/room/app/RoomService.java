package kz.kbtu.roombook.room.app;

import kz.kbtu.roombook.audit.Audited;
import kz.kbtu.roombook.common.DuplicateRoomException;
import kz.kbtu.roombook.common.NotFoundException;
import kz.kbtu.roombook.common.RoomInUseException;
import kz.kbtu.roombook.room.infra.RoomEntity;
import kz.kbtu.roombook.room.infra.RoomRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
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

    public Page<RoomView> list(RoomFilter filter, Pageable pageable) {
        return search(filter, pageable).map(RoomView::from);
    }

    private Page<RoomEntity> search(RoomFilter filter, Pageable pageable) {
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

    @Cacheable(cacheNames = "rooms", key = "#id")
    public RoomView get(long id) {
        return RoomView.from(find(id));
    }

    @Transactional
    @Audited(action = "ROOM_CREATED")
    public RoomView create(RoomCommand cmd) {
        ensureUnique(cmd.building(), cmd.number(), null);
        return RoomView.from(rooms.save(new RoomEntity(cmd.building(), cmd.number(), cmd.capacity())));
    }

    @Transactional
    @CachePut(cacheNames = "rooms", key = "#id")
    @Audited(action = "ROOM_UPDATED")
    public RoomView update(long id, RoomCommand cmd) {
        var room = find(id);
        ensureUnique(cmd.building(), cmd.number(), id);
        room.update(cmd.building(), cmd.number(), cmd.capacity());
        return RoomView.from(room);
    }

    @Transactional
    @CacheEvict(cacheNames = "rooms", key = "#id")
    @Audited(action = "ROOM_DELETED")
    public void delete(long id) {
        var room = find(id);
        if (rooms.hasBookings(id)) {
            throw new RoomInUseException("Room " + id + " still has bookings");
        }
        rooms.delete(room);
    }

    private RoomEntity find(long id) {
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
