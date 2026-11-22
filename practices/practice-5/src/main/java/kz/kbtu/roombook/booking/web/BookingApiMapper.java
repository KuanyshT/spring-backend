package kz.kbtu.roombook.booking.web;

import kz.kbtu.roombook.booking.app.BookRoomCommand;
import kz.kbtu.roombook.booking.domain.Booking;
import kz.kbtu.roombook.booking.web.dto.BookingResponse;
import kz.kbtu.roombook.booking.web.dto.CreateBookingRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper
public interface BookingApiMapper {

    @Mapping(target = "roomId", source = "room.id")
    @Mapping(target = "roomLabel", source = "room.label")
    @Mapping(target = "start", source = "slot.start")
    @Mapping(target = "end", source = "slot.end")
    BookingResponse toResponse(Booking booking);

    List<BookingResponse> toResponses(List<Booking> bookings);

    @Mapping(target = "slot", expression = "java(new kz.kbtu.roombook.booking.domain.TimeSlot(request.start(), request.end()))")
    BookRoomCommand toCommand(CreateBookingRequest request);
}
