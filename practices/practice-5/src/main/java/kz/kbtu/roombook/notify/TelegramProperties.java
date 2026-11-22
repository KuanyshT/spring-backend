package kz.kbtu.roombook.notify;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "roombook.notify.telegram")
public record TelegramProperties(boolean enabled, @DefaultValue("roombook-admins") String chatId) {
}
