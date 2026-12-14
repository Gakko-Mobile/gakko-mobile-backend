package com.gakkomobile.schedule.academicgroup.dto;

import java.util.UUID;

public record AcademicGroupEntryResponseDTO(
        UUID id,
        String studiesName,
        String academicYear,
        String semesterName,
        String name,
        int regularStudentsNum,
        int itnStudentsNum
) {
}
