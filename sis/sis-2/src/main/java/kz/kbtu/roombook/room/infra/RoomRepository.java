package kz.kbtu.roombook.room.infra;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RoomRepository extends JpaRepository<RoomEntity, Long> {

    Page<RoomEntity> findByBuildingIgnoreCase(String building, Pageable pageable);

    Page<RoomEntity> findByCapacityGreaterThanEqual(int capacity, Pageable pageable);

    Page<RoomEntity> findByBuildingIgnoreCaseAndCapacityGreaterThanEqual(String building, int capacity, Pageable pageable);

    Optional<RoomEntity> findByBuildingIgnoreCaseAndNumberIgnoreCase(String building, String number);

    @Query(value = "select exists(select 1 from bookings where room_id = :id)", nativeQuery = true)
    boolean hasBookings(@Param("id") long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RoomEntity> findWithLockById(Long id);
}
