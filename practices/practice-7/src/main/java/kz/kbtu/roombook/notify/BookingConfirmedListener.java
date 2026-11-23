package kz.kbtu.roombook.notify;

import kz.kbtu.roombook.booking.domain.BookingConfirmed;
import kz.kbtu.roombook.config.KafkaConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class BookingConfirmedListener {

    private static final Logger log = LoggerFactory.getLogger(BookingConfirmedListener.class);

    private final ProcessedEvents processed;
    private final BookingNotifier notifier;

    public BookingConfirmedListener(ProcessedEvents processed, BookingNotifier notifier) {
        this.processed = processed;
        this.notifier = notifier;
    }

    @KafkaListener(topics = KafkaConfig.BOOKING_CONFIRMED, groupId = "roombook-notifications")
    @Transactional
    public void on(BookingConfirmed event) {
        if (event.schemaVersion() != BookingConfirmed.SCHEMA_VERSION) {
            throw new UnsupportedEventException("Unsupported BookingConfirmed schemaVersion " + event.schemaVersion());
        }
        if (!processed.markIfNew(event.eventId())) {
            log.info("Duplicate BookingConfirmed {} for booking {} skipped", event.eventId(), event.bookingId());
            return;
        }
        notifier.confirmed(event);
    }
}
