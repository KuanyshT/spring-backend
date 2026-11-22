package kz.kbtu.roombook.booking.app;

import kz.kbtu.roombook.booking.domain.TimeSlot;

public record BookRoomCommand(long roomId, String organizer, String purpose, TimeSlot slot, int attendees) {
}
