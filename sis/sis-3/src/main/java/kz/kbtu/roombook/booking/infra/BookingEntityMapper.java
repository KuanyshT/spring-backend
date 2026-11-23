package kz.kbtu.roombook.booking.infra;

import kz.kbtu.roombook.booking.domain.Booking;
import kz.kbtu.roombook.booking.domain.RoomRef;
import kz.kbtu.roombook.room.infra.RoomEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface BookingEntityMapper {

    @Mapping(target = "slot", expression = "java(new kz.kbtu.roombook.booking.domain.TimeSlot(entity.getStartsAt(), entity.getEndsAt()))")
    Booking toDomain(BookingEntity entity);

    @Mapping(target = "id", source = "booking.id")
    @Mapping(target = "room", source = "room")
    @Mapping(target = "startsAt", source = "booking.slot.start")
    @Mapping(target = "endsAt", source = "booking.slot.end")
    BookingEntity toEntity(Booking booking, RoomEntity room);

    default RoomRef toRef(RoomEntity room) {
        return new RoomRef(room.getId(), room.getBuilding(), room.getNumber(), room.getCapacity());
    }
}
