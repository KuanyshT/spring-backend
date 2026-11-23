package kz.kbtu.roombook.booking.domain;

public record RoomRef(long id, String building, String number, int capacity) {

    public String label() {
        return building + "-" + number;
    }
}
