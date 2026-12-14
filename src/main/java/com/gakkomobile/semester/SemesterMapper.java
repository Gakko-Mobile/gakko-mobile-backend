package com.gakkomobile.semester;

import com.gakkomobile.semester.dto.SemesterResponseDTO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SemesterMapper {

    SemesterResponseDTO toDto(SemesterEntity entity);
}
