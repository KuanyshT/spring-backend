package kz.kbtu.roombook.booking;

import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class InMemoryBookingRepository implements BookingRepository {

    private final Map<Long, Booking> bookings = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    @Override
    public List<Booking> findAll() {
        return bookings.values().stream().sorted(Comparator.comparing(Booking::getId)).toList();
    }

    @Override
    public List<Booking> findByRoomId(long roomId) {
        return findAll().stream().filter(b -> b.getRoom().getId() == roomId).toList();
    }

    @Override
    public Optional<Booking> findById(long id) {
        return Optional.ofNullable(bookings.get(id));
    }

    @Override
    public Booking save(Booking booking) {
        if (booking.getId() == null) {
            booking.setId(ids.incrementAndGet());
        }
        bookings.put(booking.getId(), booking);
        return booking;
    }

    @Override
    public void deleteById(long id) {
        bookings.remove(id);
    }
}
