package kz.kbtu.roombook.booking.infra.timetable;

import java.time.LocalTime;

public record TimetablePair(String subject, LocalTime from, LocalTime to) {
}
