package kz.kbtu.roombook.common;

public class BookingConflictException extends RuntimeException {

    private final long conflictingId;

    public BookingConflictException(long conflictingId) {
        super("The room is already booked for that time (booking " + conflictingId + ")");
        this.conflictingId = conflictingId;
    }

    public long conflictingId() {
        return conflictingId;
    }
}
