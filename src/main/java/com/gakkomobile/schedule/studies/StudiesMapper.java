package com.gakkomobile.schedule.studies;

import com.gakkomobile.schedule.studies.dto.StudiesResponseDTO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface StudiesMapper {

    StudiesResponseDTO toDto(StudiesEntity entity);
}