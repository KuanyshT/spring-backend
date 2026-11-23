package kz.kbtu.roombook.booking.app;

import kz.kbtu.roombook.booking.domain.BlockedSlots;
import kz.kbtu.roombook.booking.domain.BlockedTime;
import kz.kbtu.roombook.booking.domain.Booking;
import kz.kbtu.roombook.booking.domain.BookingConfirmed;
import kz.kbtu.roombook.booking.domain.BookingRepository;
import kz.kbtu.roombook.booking.domain.BookingStatus;
import kz.kbtu.roombook.booking.domain.RoomCatalog;
import kz.kbtu.roombook.booking.domain.RoomRef;
import kz.kbtu.roombook.booking.domain.TimeSlot;
import kz.kbtu.roombook.booking.domain.Timetable;
import kz.kbtu.roombook.common.BookingConflictException;
import kz.kbtu.roombook.common.BusinessRuleException;
import kz.kbtu.roombook.common.NotFoundException;
import kz.kbtu.roombook.common.TimetableConflictException;
import org.springframework.context.ApplicationEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookRoomServiceTest {

    private static final RoomRef ROOM = new RoomRef(1L, "Main", "501", 40);
    private static final LocalDateTime DAY = LocalDateTime.of(2026, 12, 1, 0, 0);
    private static final Instant NOW = Instant.parse("2026-11-23T04:00:00Z");

    @Mock
    RoomCatalog rooms;
    @Mock
    BookingRepository bookings;
    @Mock
    ApplicationEventPublisher events;
    @Mock
    Timetable timetable;
    @Captor
    ArgumentCaptor<Booking> saved;

    BookRoomService service;

    @BeforeEach
    void setUp() {
        service = new BookRoomService(rooms, bookings, events, timetable, Clock.fixed(NOW, ZoneId.of("Asia/Almaty")));
        lenient().when(timetable.blockedSlots(any(), any())).thenReturn(new BlockedSlots(List.of(), false));
    }

    private BookRoomCommand command(int fromHour, int toHour, int attendees) {
        return new BookRoomCommand(1L, "student@kbtu.kz", "Study group",
                new TimeSlot(DAY.plusHours(fromHour), DAY.plusHours(toHour)), attendees);
    }

    private static Booking withId(Booking b, long id) {
        return new Booking(id, b.getRoom(), b.getOrganizer(), b.getPurpose(), b.getSlot(), b.getAttendees(), b.getStatus(), b.getCreatedAt());
    }

    private static Booking existing(long id, BookingStatus status) {
        return new Booking(id, ROOM, "other@kbtu.kz", "Club", new TimeSlot(DAY.plusHours(10), DAY.plusHours(12)), 5, status, NOW);
    }

    @Test
    void booksWhenSlotFree() {
        when(rooms.lockForBooking(1L)).thenReturn(Optional.of(ROOM));
        when(bookings.findOverlapping(1L, command(10, 11, 5).slot())).thenReturn(List.of());
        when(bookings.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 51L));

        service.book(command(10, 11, 5));

        verify(bookings).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(saved.getValue().getRoom()).isEqualTo(ROOM);
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(NOW);
        var event = ArgumentCaptor.forClass(BookingConfirmed.class);
        verify(events).publishEvent(event.capture());
        assertThat(event.getValue().bookingId()).isEqualTo(51L);
        assertThat(event.getValue().roomLabel()).isEqualTo("Main-501");
        assertThat(event.getValue().occurredAt()).isEqualTo(NOW);
        assertThat(event.getValue().schemaVersion()).isEqualTo(1);
        assertThat(event.getValue().eventId()).isNotNull();
    }

    @Test
    void rejectsSlotBlockedByTimetable() {
        when(rooms.lockForBooking(1L)).thenReturn(Optional.of(ROOM));
        var pair = new BlockedTime(new TimeSlot(DAY.plusHours(10).plusMinutes(30), DAY.plusHours(11).plusMinutes(20)), "Algorithms");
        when(timetable.blockedSlots(ROOM, DAY.toLocalDate())).thenReturn(new BlockedSlots(List.of(pair), false));

        assertThatThrownBy(() -> service.book(command(10, 11, 5)))
                .isInstanceOf(TimetableConflictException.class)
                .hasMessageContaining("Algorithms");
        verify(bookings, never()).save(any());
    }

    @Test
    void booksWhenTimetableUnavailable() {
        when(rooms.lockForBooking(1L)).thenReturn(Optional.of(ROOM));
        when(timetable.blockedSlots(ROOM, DAY.toLocalDate())).thenReturn(new BlockedSlots(List.of(), true));
        when(bookings.findOverlapping(any(Long.class), any())).thenReturn(List.of());
        when(bookings.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 52L));

        assertThat(service.book(command(10, 11, 5)).getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void rejectsOverlap() {
        when(rooms.lockForBooking(1L)).thenReturn(Optional.of(ROOM));
        when(bookings.findOverlapping(any(Long.class), any())).thenReturn(List.of(existing(7L, BookingStatus.CONFIRMED)));

        assertThatThrownBy(() -> service.book(command(11, 13, 5)))
                .isInstanceOfSatisfying(BookingConflictException.class, ex -> assertThat(ex.conflictingId()).isEqualTo(7L));
        verify(bookings, never()).save(any());
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void rejectsOverCapacity() {
        when(rooms.lockForBooking(1L)).thenReturn(Optional.of(ROOM));

        assertThatThrownBy(() -> service.book(command(10, 11, 41))).isInstanceOf(BusinessRuleException.class);
        verify(bookings, never()).save(any());
    }

    @Test
    void missingRoomThrowsNotFound() {
        when(rooms.lockForBooking(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.book(command(10, 11, 5))).isInstanceOf(NotFoundException.class);
    }

    @Test
    void cancelSetsStatusCancelledWithoutOverlapCheck() {
        when(bookings.findById(3L)).thenReturn(Optional.of(existing(3L, BookingStatus.CONFIRMED)));
        when(bookings.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var result = service.changeStatus(3L, BookingStatus.CANCELLED);

        assertThat(result.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        verify(bookings, never()).findOverlapping(any(Long.class), any());
    }

    @Test
    void reconfirmChecksOverlap() {
        when(bookings.findById(3L)).thenReturn(Optional.of(existing(3L, BookingStatus.CANCELLED)));
        when(bookings.findOverlapping(any(Long.class), any())).thenReturn(List.of(existing(9L, BookingStatus.CONFIRMED)));

        assertThatThrownBy(() -> service.changeStatus(3L, BookingStatus.CONFIRMED))
                .isInstanceOf(BookingConflictException.class);
    }

    @Test
    void deleteMissingBookingThrowsNotFound() {
        when(bookings.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(5L)).isInstanceOf(NotFoundException.class);
    }
}
