package kz.kbtu.roombook.booking.infra;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface SpringDataBookings extends JpaRepository<BookingEntity, Long> {

    @Query("""
            select b from BookingEntity b
            where b.room.id = :roomId
              and b.status = kz.kbtu.roombook.booking.domain.BookingStatus.CONFIRMED
              and b.startsAt < :end and b.endsAt > :start
            """)
    List<BookingEntity> findOverlapping(@Param("roomId") long roomId,
                                        @Param("start") LocalDateTime start,
                                        @Param("end") LocalDateTime end);

    @Query(value = "select b from BookingEntity b join fetch b.room",
            countQuery = "select count(b) from BookingEntity b")
    Page<BookingEntity> findAllWithRoom(Pageable pageable);

    @Query("select b from BookingEntity b join fetch b.room where b.room.id = :roomId order by b.startsAt")
    List<BookingEntity> findByRoomIdWithRoom(@Param("roomId") long roomId);
}
