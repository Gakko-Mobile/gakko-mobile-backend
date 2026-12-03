package com.gakkomobile.groupclass;

import com.gakkomobile.subject.SubjectType;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

public record GroupClassSearchCriteria(
        LocalDate startDate,
        LocalDate endDate,
        UUID buildingId,
        UUID studyId,
        UUID semesterId,
        Set<UUID> groupIds,
        Set<SubjectType> classTypes,
        String userEmail
) {
}
