package kz.kbtu.roombook.common;

public class TimetableConflictException extends RuntimeException {

    public TimetableConflictException(String reason) {
        super("The room is taken by the KBTU timetable at that time: " + reason);
    }
}
