package com.gakkomobile.schedule.academicgroup;

import com.gakkomobile.schedule.academicgroup.dto.AcademicGroupEntryResponseDTO;
import com.gakkomobile.security.user.Role;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.Objects;

@Mapper(componentModel = "spring")
interface AcademicGroupMapper {

    @Mapping(source = "studies.name", target = "studiesName")
    @Mapping(source = "semester.name", target = "semesterName")
    @Mapping(source = ".", target = "regularStudentsNum", qualifiedByName = "countRegularStudents")
    @Mapping(source = ".", target = "itnStudentsNum", qualifiedByName = "countItnStudents")
    AcademicGroupEntryResponseDTO toDto(AcademicGroupEntity entity);

    @Named("countRegularStudents")
    default int countRegularStudents(AcademicGroupEntity group) {
        if (Objects.isNull(group) || Objects.isNull(group.getMemberships())) {
            return 0;
        }
        return (int) group.getMemberships().stream()
                .filter(membership -> membership.getUser().getRole() == Role.STUDENT && !membership.isItn())
                .count();
    }

    @Named("countItnStudents")
    default int countItnStudents(AcademicGroupEntity group) {
        if (Objects.isNull(group) || Objects.isNull(group.getMemberships())) {
            return 0;
        }
        return (int) group.getMemberships().stream()
                .filter(membership -> membership.getUser().getRole() == Role.STUDENT && membership.isItn())
                .count();
    }
}
