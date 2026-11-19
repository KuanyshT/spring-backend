package kz.kbtu.roombook.room;

import java.util.List;
import java.util.Optional;

public interface RoomRepository {

    List<Room> findAll();

    Optional<Room> findById(long id);

    Optional<Room> findByBuildingAndNumber(String building, String number);

    Room save(Room room);

    void deleteById(long id);
}
