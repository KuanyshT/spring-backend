package kz.kbtu.roombook.notify;

import kz.kbtu.roombook.booking.domain.BookingConfirmed;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component("telegram")
@ConditionalOnProperty(prefix = "roombook.notify.telegram", name = "enabled", havingValue = "true")
public class TelegramNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(TelegramNotificationSender.class);

    private final String chatId;

    public TelegramNotificationSender(TelegramProperties props) {
        this.chatId = props.chatId();
    }

    @Override
    public void send(BookingConfirmed event) {
        log.info("TELEGRAM to {}: room {} booked for {} people", chatId, event.roomLabel(), event.attendees());
    }
}
