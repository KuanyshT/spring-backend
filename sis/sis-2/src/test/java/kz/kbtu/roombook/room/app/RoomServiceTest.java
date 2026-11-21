package kz.kbtu.roombook.room.app;

import kz.kbtu.roombook.common.DuplicateRoomException;
import kz.kbtu.roombook.common.NotFoundException;
import kz.kbtu.roombook.common.RoomInUseException;
import kz.kbtu.roombook.room.infra.RoomEntity;
import kz.kbtu.roombook.room.infra.RoomRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock
    RoomRepository rooms;
    @InjectMocks
    RoomService service;

    private static RoomEntity room(long id, String building, String number) {
        var r = new RoomEntity(building, number, 30);
        ReflectionTestUtils.setField(r, "id", id);
        return r;
    }

    @Test
    void listWithBothFiltersUsesCombinedQuery() {
        var pageable = PageRequest.of(0, 5);
        Page<RoomEntity> page = new PageImpl<>(List.of(room(2, "Main", "502")));
        when(rooms.findByBuildingIgnoreCaseAndCapacityGreaterThanEqual("Main", 50, pageable)).thenReturn(page);

        assertThat(service.list(new RoomFilter("Main", 50), pageable).getContent()).hasSize(1);
    }

    @Test
    void listWithoutFiltersUsesFindAll() {
        var pageable = PageRequest.of(0, 5);
        when(rooms.findAll(pageable)).thenReturn(Page.empty());

        assertThat(service.list(new RoomFilter(null, null), pageable)).isEmpty();
    }

    @Test
    void createRejectsDuplicate() {
        when(rooms.findByBuildingIgnoreCaseAndNumberIgnoreCase("main", "501")).thenReturn(Optional.of(room(1, "Main", "501")));

        assertThatThrownBy(() -> service.create(new RoomCommand("main", "501", 10)))
                .isInstanceOf(DuplicateRoomException.class);
        verify(rooms, never()).save(any());
    }

    @Test
    void updateKeepingOwnNumberIsAllowed() {
        var existing = room(1, "Main", "501");
        when(rooms.findById(1L)).thenReturn(Optional.of(existing));
        when(rooms.findByBuildingIgnoreCaseAndNumberIgnoreCase("Main", "501")).thenReturn(Optional.of(existing));

        assertThat(service.update(1L, new RoomCommand("Main", "501", 99)).getCapacity()).isEqualTo(99);
    }

    @Test
    void getMissingThrowsNotFound() {
        when(rooms.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(9L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteRoomWithBookingsThrowsRoomInUse() {
        when(rooms.findById(1L)).thenReturn(Optional.of(room(1, "Main", "501")));
        when(rooms.hasBookings(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(1L)).isInstanceOf(RoomInUseException.class);
        verify(rooms, never()).delete(any());
    }

    @Test
    void deleteFreeRoomDeletesIt() {
        var room = room(1, "Main", "501");
        when(rooms.findById(1L)).thenReturn(Optional.of(room));

        service.delete(1L);

        verify(rooms).delete(room);
    }
}
