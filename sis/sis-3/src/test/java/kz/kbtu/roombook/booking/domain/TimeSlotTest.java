package kz.kbtu.roombook.booking.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TimeSlotTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 12, 1, 10, 0);

    @Test
    void rejectsEndNotAfterStart() {
        assertThatThrownBy(() -> new TimeSlot(T, T)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TimeSlot(T, T.minusHours(1))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void overlappingSlotsOverlap() {
        assertThat(new TimeSlot(T, T.plusHours(2)).overlaps(new TimeSlot(T.plusHours(1), T.plusHours(3)))).isTrue();
        assertThat(new TimeSlot(T, T.plusHours(3)).overlaps(new TimeSlot(T.plusHours(1), T.plusHours(2)))).isTrue();
    }

    @Test
    void adjacentSlotsDoNotOverlap() {
        assertThat(new TimeSlot(T, T.plusHours(1)).overlaps(new TimeSlot(T.plusHours(1), T.plusHours(2)))).isFalse();
    }
}
