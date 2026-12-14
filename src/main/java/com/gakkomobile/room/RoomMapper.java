package com.gakkomobile.room;

import com.gakkomobile.room.dto.RoomEntryResponseDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface RoomMapper {

    @Mapping(source = "building.name", target = "buildingName")
    RoomEntryResponseDTO toDto(RoomEntity entity);
}
