package kz.kbtu.roombook.booking.web;

import jakarta.validation.constraints.Positive;
import kz.kbtu.roombook.booking.app.BookingQueryService;
import kz.kbtu.roombook.booking.web.dto.BookingResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/rooms")
public class RoomBookingsController {

    private final BookingQueryService queries;
    private final BookingApiMapper mapper;

    public RoomBookingsController(BookingQueryService queries, BookingApiMapper mapper) {
        this.queries = queries;
        this.mapper = mapper;
    }

    @GetMapping("/{id}/bookings")
    public List<BookingResponse> bookings(@PathVariable @Positive long id) {
        return mapper.toResponses(queries.forRoom(id));
    }
}
