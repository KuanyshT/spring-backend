package kz.kbtu.roombook.notify;

import kz.kbtu.roombook.booking.domain.Booking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component("email")
@Primary
public class EmailNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationSender.class);

    @Override
    public void send(Booking booking) {
        log.info("EMAIL: room {} booked for {} people", booking.getRoom().label(), booking.getAttendees());
    }
}
