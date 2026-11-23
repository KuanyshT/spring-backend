package kz.kbtu.roombook.booking.web;

import kz.kbtu.roombook.booking.app.BookRoomCommand;
import kz.kbtu.roombook.booking.domain.BlockedSlots;
import kz.kbtu.roombook.booking.domain.Booking;
import kz.kbtu.roombook.booking.web.dto.BlockedSlotResponse;
import kz.kbtu.roombook.booking.web.dto.BlockedSlotsResponse;
import kz.kbtu.roombook.booking.web.dto.BookingResponse;
import kz.kbtu.roombook.booking.web.dto.CreateBookingRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface BookingApiMapper {

    @Mapping(target = "roomId", source = "room.id")
    @Mapping(target = "roomLabel", expression = "java(booking.getRoom().label())")
    @Mapping(target = "start", source = "slot.start")
    @Mapping(target = "end", source = "slot.end")
    BookingResponse toResponse(Booking booking);

    List<BookingResponse> toResponses(List<Booking> bookings);

    default BlockedSlotsResponse toResponse(LocalDate date, BlockedSlots blocked) {
        return new BlockedSlotsResponse(date, blocked.fromFallback() ? "fallback" : "timetable",
                blocked.slots().stream()
                        .map(b -> new BlockedSlotResponse(b.slot().start(), b.slot().end(), b.reason()))
                        .toList());
    }

    @Mapping(target = "slot", expression = "java(new kz.kbtu.roombook.booking.domain.TimeSlot(request.start(), request.end()))")
    @Mapping(target = "organizer", source = "organizer")
    BookRoomCommand toCommand(CreateBookingRequest request, String organizer);
}
