package kz.kbtu.roombook.room.app;

import kz.kbtu.roombook.room.infra.RoomEntity;

public record RoomView(long id, String building, String number, int capacity) {

    public static RoomView from(RoomEntity room) {
        return new RoomView(room.getId(), room.getBuilding(), room.getNumber(), room.getCapacity());
    }
}
