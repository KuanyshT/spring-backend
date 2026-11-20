package kz.kbtu.roombook.web.dto;

import jakarta.validation.constraints.NotNull;
import kz.kbtu.roombook.booking.BookingStatus;

public record UpdateBookingStatusRequest(@NotNull BookingStatus status) {
}
