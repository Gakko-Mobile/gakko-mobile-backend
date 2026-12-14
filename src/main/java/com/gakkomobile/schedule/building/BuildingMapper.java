package com.gakkomobile.schedule.building;

import com.gakkomobile.schedule.building.dto.BuildingEntryResponseDTO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
interface BuildingMapper {

    BuildingEntryResponseDTO toDto(BuildingEntity entity);
}
