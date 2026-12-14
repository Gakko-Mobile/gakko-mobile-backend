package com.gakkomobile.subject;

import com.gakkomobile.subject.dto.SubjectResponseDTO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SubjectMapper {

    SubjectResponseDTO toDto(SubjectEntity entity);
}
