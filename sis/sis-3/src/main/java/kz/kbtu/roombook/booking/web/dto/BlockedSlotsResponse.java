package kz.kbtu.roombook.booking.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

public record BlockedSlotsResponse(
        LocalDate date,
        @Schema(description = "timetable = live data, fallback = timetable service unavailable", allowableValues = {"timetable", "fallback"})
        String source,
        List<BlockedSlotResponse> slots) {
}
