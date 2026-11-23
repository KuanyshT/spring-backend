package kz.kbtu.roombook.booking.infra.messaging;

import kz.kbtu.roombook.booking.domain.BookingConfirmed;
import kz.kbtu.roombook.config.KafkaConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
public class BookingEventsProducer {

    private static final Logger log = LoggerFactory.getLogger(BookingEventsProducer.class);

    private final KafkaTemplate<String, BookingConfirmed> kafka;

    public BookingEventsProducer(KafkaTemplate<String, BookingConfirmed> kafka) {
        this.kafka = kafka;
    }

    public CompletableFuture<SendResult<String, BookingConfirmed>> publish(BookingConfirmed event) {
        return kafka.send(KafkaConfig.BOOKING_CONFIRMED, String.valueOf(event.bookingId()), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish BookingConfirmed {} for booking {}", event.eventId(), event.bookingId(), ex);
                    } else {
                        log.info("Published BookingConfirmed for booking {} to partition {}",
                                event.bookingId(), result.getRecordMetadata().partition());
                    }
                });
    }
}
