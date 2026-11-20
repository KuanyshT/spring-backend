package kz.kbtu.roombook.booking;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class InMemoryRoomRepository implements RoomRepository {

    private final List<Room> rooms = List.of(
            new Room(1, "A", "301", 30),
            new Room(2, "A", "302", 60),
            new Room(3, "B", "105", 12)
    );

    @Override
    public Optional<Room> findByCode(String code) {
        return rooms.stream().filter(r -> r.code().equalsIgnoreCase(code)).findFirst();
    }
}
