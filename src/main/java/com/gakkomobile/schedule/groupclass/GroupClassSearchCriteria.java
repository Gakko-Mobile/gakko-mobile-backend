package com.gakkomobile.schedule.groupclass;

import com.gakkomobile.schedule.subject.SubjectType;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

record GroupClassSearchCriteria(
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
