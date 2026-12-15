package com.gakkomobile.schedule.subject;

import com.gakkomobile.schedule.subject.dto.SubjectResponseDTO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SubjectMapper {

    SubjectResponseDTO toDto(SubjectEntity entity);
}
