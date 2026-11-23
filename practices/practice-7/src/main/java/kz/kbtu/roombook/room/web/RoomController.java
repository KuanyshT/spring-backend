package kz.kbtu.roombook.room.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import kz.kbtu.roombook.room.app.RoomFilter;
import kz.kbtu.roombook.room.app.RoomService;
import kz.kbtu.roombook.room.web.dto.CreateRoomRequest;
import kz.kbtu.roombook.room.web.dto.RoomResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ProblemDetail;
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

@Tag(name = "Rooms", description = "Room catalog")
@RestController
@RequestMapping("/api/v1/rooms")
public class RoomController {

    private static final String PROBLEM = "application/problem+json";

    private final RoomService rooms;
    private final RoomApiMapper mapper;

    public RoomController(RoomService rooms, RoomApiMapper mapper) {
        this.rooms = rooms;
        this.mapper = mapper;
    }

    @Operation(summary = "List rooms, filtered by building and minimum capacity, paged and sorted")
    @ApiResponse(responseCode = "200", description = "A page of rooms")
    @ApiResponse(responseCode = "400", description = "Unknown sort property", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping
    public PagedModel<RoomResponse> list(@ParameterObject RoomFilter filter,
                                         @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return new PagedModel<>(rooms.list(filter, pageable).map(mapper::toResponse));
    }

    @Operation(summary = "Get one room (cached)")
    @ApiResponse(responseCode = "200", description = "Found")
    @ApiResponse(responseCode = "404", description = "No such room", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{id}")
    public RoomResponse get(@PathVariable @Positive long id) {
        return mapper.toResponse(rooms.get(id));
    }

    @Operation(summary = "Create a room")
    @ApiResponse(responseCode = "201", description = "Created; Location header points to the room")
    @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Building + number already exists", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired Bearer token", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<RoomResponse> create(@Valid @RequestBody CreateRoomRequest body) {
        var created = mapper.toResponse(rooms.create(mapper.toCommand(body)));
        return ResponseEntity.created(URI.create("/api/v1/rooms/" + created.id())).body(created);
    }

    @Operation(summary = "Replace a room")
    @ApiResponse(responseCode = "200", description = "Updated")
    @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "No such room", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Building + number already exists", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired Bearer token", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @PutMapping("/{id}")
    public RoomResponse update(@PathVariable @Positive long id, @Valid @RequestBody CreateRoomRequest body) {
        return mapper.toResponse(rooms.update(id, mapper.toCommand(body)));
    }

    @Operation(summary = "Delete a room")
    @ApiResponse(responseCode = "204", description = "Deleted")
    @ApiResponse(responseCode = "404", description = "No such room", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "The room still has bookings", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired Bearer token", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Only ADMIN may delete rooms", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable @Positive long id) {
        rooms.delete(id);
        return ResponseEntity.noContent().build();
    }
}
