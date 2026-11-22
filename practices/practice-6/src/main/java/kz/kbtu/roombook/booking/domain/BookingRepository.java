package kz.kbtu.roombook.booking.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface BookingRepository {

    Booking save(Booking booking);

    Optional<Booking> findById(long id);

    List<Booking> findOverlapping(long roomId, TimeSlot slot);

    Page<Booking> findAll(Pageable pageable);

    List<Booking> findByRoom(long roomId);

    void delete(long id);
}
