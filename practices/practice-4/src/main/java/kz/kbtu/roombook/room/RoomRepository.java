package kz.kbtu.roombook.room;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {

    Page<Room> findByBuildingIgnoreCase(String building, Pageable pageable);

    Page<Room> findByCapacityGreaterThanEqual(int capacity, Pageable pageable);

    Page<Room> findByBuildingIgnoreCaseAndCapacityGreaterThanEqual(String building, int capacity, Pageable pageable);

    Optional<Room> findByBuildingIgnoreCaseAndNumberIgnoreCase(String building, String number);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Room> findWithLockById(Long id);
}
