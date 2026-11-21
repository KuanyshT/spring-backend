package kz.kbtu.roombook.notify;

import kz.kbtu.roombook.booking.domain.Booking;

public interface NotificationSender {

    void send(Booking booking);
}
