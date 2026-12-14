package com.gakkomobile.schedule.groupclass.dto;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record GroupClassResponseDTO(
        UUID id,
        int regularStudentsNum,
        int itnStudentsNum,
        String subjectName,
        String subjectCode,
        String classType,
        boolean oneTime,
        Set<String> groups,
        Set<String> lecturers,
        String building,
        String room,
        String startTime,
        String endTime,
        int durationInMins,
        List<ClassSlotDTO> slots
) {

}
