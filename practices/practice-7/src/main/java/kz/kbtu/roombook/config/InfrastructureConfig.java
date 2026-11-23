package kz.kbtu.roombook.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class InfrastructureConfig {

    @Bean
    Clock clock() {
        return Clock.system(ZoneId.of("Asia/Almaty"));
    }
}
