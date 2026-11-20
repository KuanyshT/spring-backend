package kz.kbtu.roombook.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import kz.kbtu.roombook.booking.BookingService;
import kz.kbtu.roombook.web.dto.BookingResponse;
import kz.kbtu.roombook.web.dto.CreateBookingRequest;
import kz.kbtu.roombook.web.dto.UpdateBookingStatusRequest;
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

    private final BookingService bookings;

    public BookingController(BookingService bookings) {
        this.bookings = bookings;
    }

    @GetMapping
    public PagedModel<BookingResponse> list(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return new PagedModel<>(bookings.list(pageable));
    }

    @GetMapping("/{id}")
    public BookingResponse get(@PathVariable @Positive long id) {
        return bookings.get(id);
    }

    @PostMapping
    public ResponseEntity<BookingResponse> create(@Valid @RequestBody CreateBookingRequest body) {
        var created = bookings.create(body);
        return ResponseEntity.created(URI.create("/api/v1/bookings/" + created.id())).body(created);
    }

    @PatchMapping("/{id}")
    public BookingResponse updateStatus(@PathVariable @Positive long id,
                                        @Valid @RequestBody UpdateBookingStatusRequest body) {
        return bookings.updateStatus(id, body);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable @Positive long id) {
        bookings.delete(id);
        return ResponseEntity.noContent().build();
    }
}
