package kz.kbtu.roombook.room;

import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class InMemoryRoomRepository implements RoomRepository {

    private final Map<Long, Room> rooms = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    public InMemoryRoomRepository() {
        save(new Room(null, "Main", "501", 40));
        save(new Room(null, "Main", "502", 60));
        save(new Room(null, "Tole bi", "105", 12));
    }

    @Override
    public List<Room> findAll() {
        return rooms.values().stream().sorted(Comparator.comparing(Room::getId)).toList();
    }

    @Override
    public Optional<Room> findById(long id) {
        return Optional.ofNullable(rooms.get(id));
    }

    @Override
    public Optional<Room> findByBuildingAndNumber(String building, String number) {
        return rooms.values().stream()
                .filter(r -> r.getBuilding().equalsIgnoreCase(building) && r.getNumber().equalsIgnoreCase(number))
                .findFirst();
    }

    @Override
    public Room save(Room room) {
        if (room.getId() == null) {
            room.setId(ids.incrementAndGet());
        }
        rooms.put(room.getId(), room);
        return room;
    }

    @Override
    public void deleteById(long id) {
        rooms.remove(id);
    }
}
