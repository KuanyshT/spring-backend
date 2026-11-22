package kz.kbtu.roombook.booking.web.dto;

import jakarta.validation.constraints.NotNull;
import kz.kbtu.roombook.booking.domain.BookingStatus;

public record UpdateBookingStatusRequest(@NotNull BookingStatus status) {
}
