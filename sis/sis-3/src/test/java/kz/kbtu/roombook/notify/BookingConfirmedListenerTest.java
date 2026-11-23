package kz.kbtu.roombook.notify;

import kz.kbtu.roombook.booking.domain.BookingConfirmed;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingConfirmedListenerTest {

    private final ProcessedEvents processed = mock(ProcessedEvents.class);
    private final BookingNotifier notifier = mock(BookingNotifier.class);
    private final BookingConfirmedListener listener = new BookingConfirmedListener(processed, notifier);

    static BookingConfirmed event(int schemaVersion) {
        return new BookingConfirmed(UUID.randomUUID(), Instant.now(), schemaVersion, 7L, 1L, "Main-501",
                "student@kbtu.kz", "Study", LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(1).plusHours(1), 5);
    }

    @Test
    void notifiesOnFirstDelivery() {
        var e = event(1);
        when(processed.markIfNew(e.eventId())).thenReturn(true);

        listener.on(e);

        verify(notifier).confirmed(e);
    }

    @Test
    void skipsDuplicateDelivery() {
        var e = event(1);
        when(processed.markIfNew(e.eventId())).thenReturn(false);

        listener.on(e);

        verify(notifier, never()).confirmed(any());
    }

    @Test
    void rejectsUnsupportedSchemaVersion() {
        assertThatThrownBy(() -> listener.on(event(99))).isInstanceOf(UnsupportedEventException.class);
        verify(processed, never()).markIfNew(any());
    }
}
