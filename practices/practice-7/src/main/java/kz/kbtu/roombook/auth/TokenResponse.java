package kz.kbtu.roombook.auth;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}
