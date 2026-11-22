package kz.kbtu.roombook.booking.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import kz.kbtu.roombook.booking.app.BookRoomService;
import kz.kbtu.roombook.booking.app.BookingQueryService;
import kz.kbtu.roombook.booking.web.dto.BookingResponse;
import kz.kbtu.roombook.booking.web.dto.CreateBookingRequest;
import kz.kbtu.roombook.booking.web.dto.UpdateBookingStatusRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {

    private final BookRoomService bookRoom;
    private final BookingQueryService queries;
    private final BookingApiMapper mapper;

    public BookingController(BookRoomService bookRoom, BookingQueryService queries, BookingApiMapper mapper) {
        this.bookRoom = bookRoom;
        this.queries = queries;
        this.mapper = mapper;
    }

    @GetMapping
    public PagedModel<BookingResponse> list(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return new PagedModel<>(queries.list(pageable).map(mapper::toResponse));
    }

    @GetMapping("/{id}")
    public BookingResponse get(@PathVariable @Positive long id) {
        return mapper.toResponse(queries.get(id));
    }

    @PostMapping
    public ResponseEntity<BookingResponse> create(@Valid @RequestBody CreateBookingRequest body) {
        var created = mapper.toResponse(bookRoom.book(mapper.toCommand(body)));
        return ResponseEntity.created(URI.create("/api/v1/bookings/" + created.id())).body(created);
    }

    @PatchMapping("/{id}")
    public BookingResponse updateStatus(@PathVariable @Positive long id,
                                        @Valid @RequestBody UpdateBookingStatusRequest body) {
        return mapper.toResponse(bookRoom.changeStatus(id, body.status()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable @Positive long id) {
        bookRoom.delete(id);
        return ResponseEntity.noContent().build();
    }
}
