package kz.kbtu.roombook.room.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import kz.kbtu.roombook.room.app.RoomFilter;
import kz.kbtu.roombook.room.app.RoomService;
import kz.kbtu.roombook.room.web.dto.CreateRoomRequest;
import kz.kbtu.roombook.room.web.dto.RoomResponse;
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

@RestController
@RequestMapping("/api/v1/rooms")
public class RoomController {

    private final RoomService rooms;
    private final RoomApiMapper mapper;

    public RoomController(RoomService rooms, RoomApiMapper mapper) {
        this.rooms = rooms;
        this.mapper = mapper;
    }

    @GetMapping
    public PagedModel<RoomResponse> list(RoomFilter filter,
                                         @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return new PagedModel<>(rooms.list(filter, pageable).map(mapper::toResponse));
    }

    @GetMapping("/{id}")
    public RoomResponse get(@PathVariable @Positive long id) {
        return mapper.toResponse(rooms.get(id));
    }

    @PostMapping
    public ResponseEntity<RoomResponse> create(@Valid @RequestBody CreateRoomRequest body) {
        var created = mapper.toResponse(rooms.create(mapper.toCommand(body)));
        return ResponseEntity.created(URI.create("/api/v1/rooms/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public RoomResponse update(@PathVariable @Positive long id, @Valid @RequestBody CreateRoomRequest body) {
        return mapper.toResponse(rooms.update(id, mapper.toCommand(body)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable @Positive long id) {
        rooms.delete(id);
        return ResponseEntity.noContent().build();
    }
}
