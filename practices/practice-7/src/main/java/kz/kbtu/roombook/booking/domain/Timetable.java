package kz.kbtu.roombook.booking.domain;

import java.time.LocalDate;

public interface Timetable {

    BlockedSlots blockedSlots(RoomRef room, LocalDate date);
}
