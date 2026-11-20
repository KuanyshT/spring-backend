package kz.kbtu.roombook.booking;

import kz.kbtu.roombook.notify.BookingNotifier;
import kz.kbtu.roombook.notify.NotificationSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookingServiceTest {

    private final List<Booking> sent = new ArrayList<>();
    private BookingService service;

    @BeforeEach
    void setUp() {
        NotificationSender fake = sent::add;
        var notifier = new BookingNotifier(List.of(fake), Map.of("fake", fake));
        var clock = Clock.fixed(Instant.parse("2026-09-21T04:00:00Z"), ZoneOffset.UTC);
        service = new BookingService(new InMemoryRoomRepository(), notifier, clock);
    }

    @Test
    void notifiesEveryChannelOnConfirmation() {
        var booking = service.book(new BookingRequest("A-301", 2));

        assertThat(sent).hasSize(1);
        assertThat(booking.createdAt()).isEqualTo(Instant.parse("2026-09-21T04:00:00Z"));
        assertThat(booking.room().code()).isEqualTo("A-301");
    }

    @Test
    void rejectsMoreAttendeesThanCapacity() {
        assertThatThrownBy(() -> service.book(new BookingRequest("A-301", 999)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(sent).isEmpty();
    }

    @Test
    void rejectsUnknownRoom() {
        assertThatThrownBy(() -> service.book(new BookingRequest("Z-000", 1)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
