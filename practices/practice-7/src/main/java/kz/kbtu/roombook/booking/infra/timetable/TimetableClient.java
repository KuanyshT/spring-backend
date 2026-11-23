package kz.kbtu.roombook.booking.infra.timetable;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

import java.time.LocalDate;
import java.util.List;

@HttpExchange("/api/rooms")
public interface TimetableClient {

    @GetExchange("/{building}/{number}/pairs")
    List<TimetablePair> pairs(@PathVariable String building, @PathVariable String number, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date);
}
