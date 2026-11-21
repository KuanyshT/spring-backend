package kz.kbtu.roombook.booking.domain;

import kz.kbtu.roombook.common.BusinessRuleException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookingTest {

    private static final RoomRef ROOM = new RoomRef(1L, "Main-501", 40);
    private static final TimeSlot SLOT = new TimeSlot(LocalDateTime.of(2026, 12, 1, 10, 0), LocalDateTime.of(2026, 12, 1, 12, 0));

    @Test
    void confirmCreatesConfirmedBooking() {
        var booking = Booking.confirm(ROOM, "student@kbtu.kz", "Study", SLOT, 5, Instant.EPOCH);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(booking.getId()).isNull();
        assertThat(booking.getCreatedAt()).isEqualTo(Instant.EPOCH);
    }

    @Test
    void confirmRejectsMoreAttendeesThanCapacity() {
        assertThatThrownBy(() -> Booking.confirm(ROOM, "student@kbtu.kz", "Study", SLOT, 41, Instant.EPOCH))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Main-501");
    }

    @Test
    void cancelMakesBookingInactive() {
        var booking = Booking.confirm(ROOM, "student@kbtu.kz", "Study", SLOT, 5, Instant.EPOCH);

        booking.changeStatus(BookingStatus.CANCELLED);

        assertThat(booking.isActive()).isFalse();
    }
}
