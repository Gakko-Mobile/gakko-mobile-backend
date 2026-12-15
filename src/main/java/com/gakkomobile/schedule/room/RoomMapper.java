package com.gakkomobile.schedule.room;

import com.gakkomobile.schedule.room.dto.RoomEntryResponseDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface RoomMapper {

    @Mapping(source = "building.name", target = "buildingName")
    RoomEntryResponseDTO toDto(RoomEntity entity);
}
