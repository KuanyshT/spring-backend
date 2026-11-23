package kz.kbtu.roombook.booking.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import kz.kbtu.roombook.booking.app.BookingQueryService;
import kz.kbtu.roombook.booking.web.dto.BlockedSlotsResponse;
import kz.kbtu.roombook.booking.web.dto.BookingResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "Rooms")
@RestController
@RequestMapping("/api/v1/rooms")
public class RoomBookingsController {

    private static final String PROBLEM = "application/problem+json";

    private final BookingQueryService queries;
    private final BookingApiMapper mapper;

    public RoomBookingsController(BookingQueryService queries, BookingApiMapper mapper) {
        this.queries = queries;
        this.mapper = mapper;
    }

    @Operation(summary = "Bookings of one room, ordered by start")
    @ApiResponse(responseCode = "200", description = "Bookings of the room")
    @ApiResponse(responseCode = "404", description = "No such room",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{id}/bookings")
    public List<BookingResponse> bookings(@PathVariable @Positive long id) {
        return mapper.toResponses(queries.forRoom(id));
    }

    @Operation(summary = "Slots blocked by the KBTU timetable on a day",
            description = "Calls the timetable service with connect/read timeouts. When it is down the list is empty and source is 'fallback'.")
    @ApiResponse(responseCode = "200", description = "Blocked slots; check source")
    @ApiResponse(responseCode = "400", description = "Missing or malformed date",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "No such room",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{id}/blocked-slots")
    public BlockedSlotsResponse blockedSlots(@PathVariable @Positive long id,
                                             @Parameter(example = "2026-12-01")
                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return mapper.toResponse(date, queries.blockedSlots(id, date));
    }
}
