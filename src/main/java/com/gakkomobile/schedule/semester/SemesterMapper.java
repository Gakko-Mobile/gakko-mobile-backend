package com.gakkomobile.schedule.semester;

import com.gakkomobile.schedule.semester.dto.SemesterResponseDTO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SemesterMapper {

    SemesterResponseDTO toDto(SemesterEntity entity);
}
