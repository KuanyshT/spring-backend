package kz.kbtu.roombook.booking.web.dto;

import java.time.LocalDateTime;

public record BlockedSlotResponse(LocalDateTime start, LocalDateTime end, String reason) {
}
