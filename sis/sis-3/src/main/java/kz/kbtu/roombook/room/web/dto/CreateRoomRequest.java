package kz.kbtu.roombook.room.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateRoomRequest(
        @NotBlank @Size(max = 50) String building,
        @NotBlank @Size(max = 10) String number,
        @Min(1) @Max(500) int capacity) {
}
