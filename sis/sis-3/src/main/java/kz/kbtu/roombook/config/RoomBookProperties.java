package kz.kbtu.roombook.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "roombook")
@Validated
public record RoomBookProperties(
        @Min(1) @Max(100) @DefaultValue("20") int maxPageSize,
        @Min(0) @DefaultValue("500") long slowThresholdMs) {
}
