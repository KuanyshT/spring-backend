package kz.kbtu.roombook.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @Schema(example = "student@kbtu.kz") @NotBlank String username,
        @Schema(example = "student123") @NotBlank String password) {
}
