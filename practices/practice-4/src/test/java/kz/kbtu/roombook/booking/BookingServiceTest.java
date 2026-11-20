package kz.kbtu.roombook.booking;

import kz.kbtu.roombook.common.BookingConflictException;
import kz.kbtu.roombook.common.BusinessRuleException;
import kz.kbtu.roombook.common.NotFoundException;
import kz.kbtu.roombook.notify.BookingNotifier;
import kz.kbtu.roombook.notify.NotificationSender;
import kz.kbtu.roombook.room.Room;
import kz.kbtu.roombook.room.RoomRepository;
import kz.kbtu.roombook.web.dto.CreateBookingRequest;
import kz.kbtu.roombook.web.dto.UpdateBookingStatusRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingServiceTest {

    private static final LocalDateTime DAY = LocalDateTime.of(2026, 12, 1, 0, 0);

    private final RoomRepository rooms = mock(RoomRepository.class);
    private final BookingRepository bookings = mock(BookingRepository.class);
    private final List<Booking> sent = new ArrayList<>();
    private final Room room = new Room("Main", "501", 40);

    {
        ReflectionTestUtils.setField(room, "id", 1L);
    }
    private BookingService service;

    @BeforeEach
    void setUp() {
        NotificationSender fake = sent::add;
        var clock = Clock.fixed(Instant.parse("2026-11-23T04:00:00Z"), ZoneId.of("Asia/Almaty"));
        service = new BookingService(rooms, bookings, new BookingNotifier(List.of(fake), Map.of("fake", fake)), clock);
        when(rooms.findWithLockById(1L)).thenReturn(Optional.of(room));
        when(bookings.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            ReflectionTestUtils.setField(b, "id", 42L);
            return b;
        });
    }

    private CreateBookingRequest at(int fromHour, int toHour, int attendees) {
        return new CreateBookingRequest(1L, "student@kbtu.kz", "Study group",
                DAY.plusHours(fromHour), DAY.plusHours(toHour), attendees);
    }

    @Test
    void createConfirmsAndNotifies() {
        when(bookings.findOverlapping(anyLong(), any(), any())).thenReturn(List.of());

        var created = service.create(at(10, 11, 5));

        assertThat(created.status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(created.createdAt()).isEqualTo(Instant.parse("2026-11-23T04:00:00Z"));
        assertThat(sent).hasSize(1);
    }

    @Test
    void rejectsOverlapWithConfirmedBooking() {
        var existing = mock(Booking.class);
        when(existing.getId()).thenReturn(7L);
        when(bookings.findOverlapping(eq(1L), eq(DAY.plusHours(11)), eq(DAY.plusHours(13)))).thenReturn(List.of(existing));

        assertThatThrownBy(() -> service.create(at(11, 13, 5)))
                .isInstanceOfSatisfying(BookingConflictException.class, ex -> assertThat(ex.conflictingId()).isEqualTo(7L));
        verify(bookings, never()).save(any());
        assertThat(sent).isEmpty();
    }

    @Test
    void rejectsAttendeesOverCapacity() {
        assertThatThrownBy(() -> service.create(at(10, 11, 41))).isInstanceOf(BusinessRuleException.class);
        verify(bookings, never()).save(any());
    }

    @Test
    void rejectsMissingRoom() {
        var req = new CreateBookingRequest(999L, "student@kbtu.kz", "x", DAY, DAY.plusHours(1), 1);

        assertThatThrownBy(() -> service.create(req)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void reconfirmingCancelledBookingChecksOverlap() {
        var booking = new Booking(room, "student@kbtu.kz", "x", new TimeSlot(DAY.plusHours(10), DAY.plusHours(11)),
                5, BookingStatus.CANCELLED, Instant.now());
        var other = mock(Booking.class);
        when(other.getId()).thenReturn(9L);
        when(bookings.findById(3L)).thenReturn(Optional.of(booking));
        when(bookings.findOverlapping(anyLong(), any(), any())).thenReturn(List.of(other));

        assertThatThrownBy(() -> service.updateStatus(3L, new UpdateBookingStatusRequest(BookingStatus.CONFIRMED)))
                .isInstanceOf(BookingConflictException.class);
    }

    @Test
    void cancelDoesNotCheckOverlap() {
        var booking = new Booking(room, "student@kbtu.kz", "x", new TimeSlot(DAY.plusHours(10), DAY.plusHours(11)),
                5, BookingStatus.CONFIRMED, Instant.now());
        ReflectionTestUtils.setField(booking, "id", 3L);
        when(bookings.findById(3L)).thenReturn(Optional.of(booking));

        var updated = service.updateStatus(3L, new UpdateBookingStatusRequest(BookingStatus.CANCELLED));

        assertThat(updated.status()).isEqualTo(BookingStatus.CANCELLED);
        verify(bookings, never()).findOverlapping(anyLong(), any(), any());
    }
}
