package kz.kbtu.roombook.booking.infra;

import jakarta.persistence.EntityManagerFactory;
import kz.kbtu.roombook.TestcontainersConfiguration;
import kz.kbtu.roombook.booking.domain.Booking;
import kz.kbtu.roombook.booking.domain.BookingRepository;
import kz.kbtu.roombook.booking.domain.BookingStatus;
import kz.kbtu.roombook.booking.domain.RoomCatalog;
import kz.kbtu.roombook.booking.domain.TimeSlot;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, JpaBookingRepository.class, BookingEntityMapperImpl.class, JpaRoomCatalog.class})
class BookingPersistenceIT {

    private static final LocalDateTime DAY = LocalDateTime.of(2027, 2, 1, 0, 0);

    @Autowired
    BookingRepository bookings;
    @Autowired
    RoomCatalog rooms;
    @Autowired
    EntityManagerFactory emf;
    @Autowired
    TestEntityManager em;

    private Booking save(int fromHour, int toHour, BookingStatus status) {
        var room = rooms.lockForBooking(1L).orElseThrow();
        var booking = Booking.confirm(room, "student@kbtu.kz", "Study", new TimeSlot(DAY.plusHours(fromHour), DAY.plusHours(toHour)), 5, Instant.now());
        booking.changeStatus(status);
        return bookings.save(booking);
    }

    @Test
    void savedBookingRoundTripsThroughMapper() {
        var saved = save(10, 12, BookingStatus.CONFIRMED);

        var loaded = bookings.findById(saved.getId()).orElseThrow();

        assertThat(loaded.getRoom().label()).isEqualTo("Main-501");
        assertThat(loaded.getRoom().capacity()).isEqualTo(40);
        assertThat(loaded.getSlot()).isEqualTo(new TimeSlot(DAY.plusHours(10), DAY.plusHours(12)));
        assertThat(loaded.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void findOverlappingReturnsOnlyConfirmedOverlaps() {
        var confirmed = save(10, 12, BookingStatus.CONFIRMED);
        save(10, 12, BookingStatus.CANCELLED);
        save(12, 13, BookingStatus.CONFIRMED);

        var overlapping = bookings.findOverlapping(1L, new TimeSlot(DAY.plusHours(11), DAY.plusHours(12)));

        assertThat(overlapping).extracting(Booking::getId).containsExactly(confirmed.getId());
    }

    @Test
    void findAllLoadsRoomsWithoutNPlusOne() {
        save(8, 9, BookingStatus.CONFIRMED);
        save(9, 10, BookingStatus.CONFIRMED);
        save(10, 11, BookingStatus.CONFIRMED);
        em.flush();
        em.clear();
        var stats = emf.unwrap(SessionFactory.class).getStatistics();
        stats.clear();

        var page = bookings.findAll(PageRequest.of(0, 2));

        assertThat(page.getContent()).allSatisfy(b -> assertThat(b.getRoom().label()).isEqualTo("Main-501"));
        assertThat(stats.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void lockForUnknownRoomIsEmpty() {
        assertThat(rooms.lockForBooking(999L)).isEmpty();
    }
}
