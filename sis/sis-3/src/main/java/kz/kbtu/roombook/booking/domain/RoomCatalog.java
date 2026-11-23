package kz.kbtu.roombook.booking.domain;

import java.util.Optional;

public interface RoomCatalog {

    Optional<RoomRef> lockForBooking(long roomId);

    Optional<RoomRef> find(long roomId);

    boolean exists(long roomId);
}
