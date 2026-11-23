package kz.kbtu.roombook.booking.infra.messaging;

import kz.kbtu.roombook.booking.domain.BookingConfirmed;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class BookingEventsRelay {

    private final BookingEventsProducer producer;

    public BookingEventsRelay(BookingEventsProducer producer) {
        this.producer = producer;
    }

    @TransactionalEventListener
    public void publish(BookingConfirmed event) {
        producer.publish(event);
    }
}
