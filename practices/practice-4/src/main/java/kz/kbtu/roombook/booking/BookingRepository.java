package kz.kbtu.roombook.booking;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("""
            select b from Booking b
            where b.room.id = :roomId
              and b.status = kz.kbtu.roombook.booking.BookingStatus.CONFIRMED
              and b.slot.start < :end and b.slot.end > :start
            """)
    List<Booking> findOverlapping(@Param("roomId") long roomId,
                                  @Param("start") LocalDateTime start,
                                  @Param("end") LocalDateTime end);

    @Query(value = "select b from Booking b join fetch b.room",
            countQuery = "select count(b) from Booking b")
    Page<Booking> findAllWithRoom(Pageable pageable);

    List<Booking> findByRoomIdOrderBySlotStart(long roomId);

    boolean existsByRoomId(long roomId);
}
