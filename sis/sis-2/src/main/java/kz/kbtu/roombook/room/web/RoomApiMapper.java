package kz.kbtu.roombook.room.web;

import kz.kbtu.roombook.room.app.RoomCommand;
import kz.kbtu.roombook.room.infra.RoomEntity;
import kz.kbtu.roombook.room.web.dto.CreateRoomRequest;
import kz.kbtu.roombook.room.web.dto.RoomResponse;
import org.mapstruct.Mapper;

@Mapper
public interface RoomApiMapper {

    RoomResponse toResponse(RoomEntity room);

    RoomCommand toCommand(CreateRoomRequest request);
}
