package kz.kbtu.roombook.booking.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import kz.kbtu.roombook.validation.ValidTimeRange;

import java.time.LocalDateTime;

@ValidTimeRange
public record CreateBookingRequest(
        @NotNull @Positive Long roomId,
        @NotBlank @Email String organizer,
        @NotBlank @Size(max = 200) String purpose,
        @NotNull @Future LocalDateTime start,
        @NotNull @Future LocalDateTime end,
        @Min(1) @Max(300) int attendees) {
}
