package kz.kbtu.roombook.web.dto;

import kz.kbtu.roombook.room.Room;

public record RoomResponse(long id, String building, String number, int capacity) {

    public static RoomResponse from(Room room) {
        return new RoomResponse(room.getId(), room.getBuilding(), room.getNumber(), room.getCapacity());
    }
}
