package kz.kbtu.roombook.booking.infra.timetable;

import kz.kbtu.roombook.booking.domain.BlockedSlots;
import kz.kbtu.roombook.booking.domain.BlockedTime;
import kz.kbtu.roombook.booking.domain.RoomRef;
import kz.kbtu.roombook.booking.domain.TimeSlot;
import kz.kbtu.roombook.booking.domain.Timetable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.time.LocalDate;

@Component
public class TimetableAdapter implements Timetable {

    private static final Logger log = LoggerFactory.getLogger(TimetableAdapter.class);

    private final TimetableClient client;

    public TimetableAdapter(TimetableClient client) {
        this.client = client;
    }

    @Override
    public BlockedSlots blockedSlots(RoomRef room, LocalDate date) {
        try {
            var slots = client.pairs(room.building(), room.number(), date).stream()
                    .map(p -> new BlockedTime(new TimeSlot(date.atTime(p.from()), date.atTime(p.to())), p.subject()))
                    .toList();
            return new BlockedSlots(slots, false);
        } catch (RestClientException ex) {
            log.warn("Timetable call failed for {} on {}: {}", room.label(), date, ex.getClass().getSimpleName());
            return BlockedSlots.unavailable();
        }
    }
}
