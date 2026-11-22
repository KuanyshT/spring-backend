package kz.kbtu.roombook.notify;

import kz.kbtu.roombook.booking.domain.Booking;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class BookingNotifier {

    private final List<NotificationSender> all;
    private final Map<String, NotificationSender> byName;

    public BookingNotifier(List<NotificationSender> all, Map<String, NotificationSender> byName) {
        this.all = all;
        this.byName = byName;
    }

    public void confirmed(Booking booking) {
        all.forEach(sender -> sender.send(booking));
    }

    public void via(String channel, Booking booking) {
        var sender = byName.get(channel);
        if (sender == null) {
            throw new IllegalArgumentException("Unknown channel " + channel);
        }
        sender.send(booking);
    }

    public Set<String> channels() {
        return byName.keySet();
    }
}
