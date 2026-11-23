package kz.kbtu.roombook.booking.app;

import kz.kbtu.roombook.booking.domain.BookingRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component("bookingGuard")
public class BookingGuard {

    private final BookingRepository bookings;

    public BookingGuard(BookingRepository bookings) {
        this.bookings = bookings;
    }

    @Transactional(readOnly = true)
    public boolean isOwner(long bookingId, Authentication auth) {
        return bookings.findById(bookingId)
                .map(b -> b.getOrganizer().equals(auth.getName()))
                .orElse(true);
    }
}
