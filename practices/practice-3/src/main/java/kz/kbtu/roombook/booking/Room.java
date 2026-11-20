package kz.kbtu.roombook.booking;

public record Room(long id, String building, String number, int capacity) {

    public String code() {
        return building + "-" + number;
    }
}
