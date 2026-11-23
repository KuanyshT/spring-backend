package kz.kbtu.roombook.notify;

import kz.kbtu.roombook.booking.domain.BookingConfirmed;

public interface NotificationSender {

    void send(BookingConfirmed event);
}
