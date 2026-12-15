package com.gakkomobile.schedule.groupclass.dto;

import java.util.Set;
import java.util.UUID;

public record GroupClassEntryResponseDTO(
        UUID id,
        UUID groupClassId,
        String startTime,
        String endTime,
        String subjectName,
        String subjectCode,
        String classType,
        boolean oneTime,
        String room,
        String building,
        Set<String> lecturers
) {
}
