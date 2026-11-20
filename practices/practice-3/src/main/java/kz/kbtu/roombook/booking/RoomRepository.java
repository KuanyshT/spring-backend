package kz.kbtu.roombook.booking;

import java.util.Optional;

public interface RoomRepository {

    Optional<Room> findByCode(String code);
}
