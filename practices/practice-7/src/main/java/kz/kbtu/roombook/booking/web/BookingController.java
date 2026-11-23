package kz.kbtu.roombook.booking.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import kz.kbtu.roombook.booking.app.BookRoomService;
import kz.kbtu.roombook.booking.app.BookingQueryService;
import kz.kbtu.roombook.booking.web.dto.BookingResponse;
import kz.kbtu.roombook.booking.web.dto.CreateBookingRequest;
import kz.kbtu.roombook.booking.web.dto.UpdateBookingStatusRequest;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@Tag(name = "Bookings", description = "Room bookings")
@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {

    private static final String PROBLEM = "application/problem+json";

    private final BookRoomService bookRoom;
    private final BookingQueryService queries;
    private final BookingApiMapper mapper;

    public BookingController(BookRoomService bookRoom, BookingQueryService queries, BookingApiMapper mapper) {
        this.bookRoom = bookRoom;
        this.queries = queries;
        this.mapper = mapper;
    }

    @Operation(summary = "List bookings, paged and sorted")
    @ApiResponse(responseCode = "200", description = "A page of bookings")
    @ApiResponse(responseCode = "400", description = "Unknown sort property",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping
    public PagedModel<BookingResponse> list(@ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return new PagedModel<>(queries.list(pageable).map(mapper::toResponse));
    }

    @Operation(summary = "Get one booking")
    @ApiResponse(responseCode = "200", description = "Found")
    @ApiResponse(responseCode = "404", description = "No such booking",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{id}")
    public BookingResponse get(@Parameter(example = "1") @PathVariable @Positive long id) {
        return mapper.toResponse(queries.get(id));
    }

    @Operation(summary = "Book a room as the logged-in user (organizer = token subject)",
            description = "Rejected when the slot overlaps a confirmed booking or a timetable pair. "
                    + "If the timetable service is down the booking is accepted without that check.")
    @ApiResponse(responseCode = "201", description = "Booked; Location header points to the booking")
    @ApiResponse(responseCode = "400", description = "Invalid request or more attendees than the room holds",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "No such room",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Overlaps another booking (conflictingBookingId) or a timetable pair",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired Bearer token", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<BookingResponse> create(@Valid @RequestBody CreateBookingRequest body,
                                                  @AuthenticationPrincipal Jwt jwt) {
        var created = mapper.toResponse(bookRoom.book(mapper.toCommand(body, jwt.getSubject())));
        return ResponseEntity.created(URI.create("/api/v1/bookings/" + created.id())).body(created);
    }

    @Operation(summary = "Change the status of a booking (cancel or re-confirm)")
    @ApiResponse(responseCode = "200", description = "Updated")
    @ApiResponse(responseCode = "400", description = "Unknown status",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "No such booking",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Re-confirming would overlap another booking",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired Bearer token", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Only the organizer or an ADMIN", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @PatchMapping("/{id}")
    public BookingResponse updateStatus(@PathVariable @Positive long id,
                                        @Valid @RequestBody UpdateBookingStatusRequest body) {
        return mapper.toResponse(bookRoom.changeStatus(id, body.status()));
    }

    @Operation(summary = "Delete a booking")
    @ApiResponse(responseCode = "204", description = "Deleted")
    @ApiResponse(responseCode = "404", description = "No such booking",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired Bearer token", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Only the organizer or an ADMIN", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable @Positive long id) {
        bookRoom.delete(id);
        return ResponseEntity.noContent().build();
    }
}
