package kz.kbtu.roombook.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import kz.kbtu.roombook.booking.BookingService;
import kz.kbtu.roombook.room.RoomService;
import kz.kbtu.roombook.web.dto.BookingResponse;
import kz.kbtu.roombook.web.dto.CreateRoomRequest;
import kz.kbtu.roombook.web.dto.RoomFilter;
import kz.kbtu.roombook.web.dto.RoomResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/rooms")
public class RoomController {

    private final RoomService rooms;
    private final BookingService bookings;

    public RoomController(RoomService rooms, BookingService bookings) {
        this.rooms = rooms;
        this.bookings = bookings;
    }

    @GetMapping
    public PagedModel<RoomResponse> list(RoomFilter filter,
                                         @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return new PagedModel<>(rooms.list(filter, pageable));
    }

    @GetMapping("/{id}")
    public RoomResponse get(@PathVariable @Positive long id) {
        return rooms.get(id);
    }

    @GetMapping("/{id}/bookings")
    public List<BookingResponse> bookings(@PathVariable @Positive long id) {
        return bookings.listForRoom(id);
    }

    @PostMapping
    public ResponseEntity<RoomResponse> create(@Valid @RequestBody CreateRoomRequest body) {
        var created = rooms.create(body);
        return ResponseEntity.created(URI.create("/api/v1/rooms/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public RoomResponse update(@PathVariable @Positive long id, @Valid @RequestBody CreateRoomRequest body) {
        return rooms.update(id, body);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable @Positive long id) {
        rooms.delete(id);
        return ResponseEntity.noContent().build();
    }
}
