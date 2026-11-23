package kz.kbtu.roombook.common;

public class RoomInUseException extends RuntimeException {

    public RoomInUseException(String message) {
        super(message);
    }
}
