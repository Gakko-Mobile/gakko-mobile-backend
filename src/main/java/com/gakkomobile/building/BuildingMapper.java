package com.gakkomobile.building;

import com.gakkomobile.building.dto.BuildingEntryResponseDTO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BuildingMapper {

    BuildingEntryResponseDTO toDto(BuildingEntity entity);
}
