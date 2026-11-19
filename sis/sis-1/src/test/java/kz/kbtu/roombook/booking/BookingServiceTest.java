package kz.kbtu.roombook.booking;

import kz.kbtu.roombook.common.BookingConflictException;
import kz.kbtu.roombook.common.BusinessRuleException;
import kz.kbtu.roombook.common.NotFoundException;
import kz.kbtu.roombook.notify.BookingNotifier;
import kz.kbtu.roombook.notify.NotificationSender;
import kz.kbtu.roombook.room.InMemoryRoomRepository;
import kz.kbtu.roombook.room.Room;
import kz.kbtu.roombook.web.dto.CreateBookingRequest;
import kz.kbtu.roombook.web.dto.UpdateBookingStatusRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookingServiceTest {

    private static final LocalDateTime DAY = LocalDateTime.of(2026, 12, 1, 0, 0);

    private final List<Booking> sent = new ArrayList<>();
    private BookingService service;
    private long roomId;

    @BeforeEach
    void setUp() {
        NotificationSender fake = sent::add;
        var rooms = new InMemoryRoomRepository();
        roomId = rooms.save(new Room(null, "Main", "501", 40)).getId();
        var clock = Clock.fixed(Instant.parse("2026-11-23T04:00:00Z"), ZoneId.of("Asia/Almaty"));
        service = new BookingService(rooms, new InMemoryBookingRepository(),
                new BookingNotifier(List.of(fake), Map.of("fake", fake)), clock);
    }

    private CreateBookingRequest at(int fromHour, int toHour, int attendees) {
        return new CreateBookingRequest(roomId, "student@kbtu.kz", "Study group",
                DAY.plusHours(fromHour), DAY.plusHours(toHour), attendees);
    }

    @Test
    void createConfirmsAndNotifies() {
        var created = service.create(at(10, 11, 5));

        assertThat(created.status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(created.roomLabel()).isEqualTo("Main-501");
        assertThat(sent).hasSize(1);
    }

    @Test
    void rejectsOverlapWithConfirmedBooking() {
        var first = service.create(at(10, 12, 5));

        assertThatThrownBy(() -> service.create(at(11, 13, 5)))
                .isInstanceOfSatisfying(BookingConflictException.class,
                        ex -> assertThat(ex.conflictingId()).isEqualTo(first.id()));
    }

    @Test
    void adjacentSlotsDoNotConflict() {
        service.create(at(10, 11, 5));

        assertThat(service.create(at(11, 12, 5)).status()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void cancelledBookingDoesNotBlockSlot() {
        var first = service.create(at(10, 12, 5));
        service.updateStatus(first.id(), new UpdateBookingStatusRequest(BookingStatus.CANCELLED));

        assertThat(service.create(at(10, 12, 5)).status()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void rejectsAttendeesOverCapacity() {
        assertThatThrownBy(() -> service.create(at(10, 11, 41)))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(sent).isEmpty();
    }

    @Test
    void rejectsMissingRoom() {
        var req = new CreateBookingRequest(999L, "student@kbtu.kz", "x", DAY, DAY.plusHours(1), 1);

        assertThatThrownBy(() -> service.create(req)).isInstanceOf(NotFoundException.class);
    }
}
