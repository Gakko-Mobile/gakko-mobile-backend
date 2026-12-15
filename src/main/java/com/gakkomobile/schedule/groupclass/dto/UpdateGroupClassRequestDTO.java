package com.gakkomobile.schedule.groupclass.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;

public record UpdateGroupClassRequestDTO(
        @NotNull UUID subjectId,
        @NotNull UUID roomId,
        @NotEmpty Set<@NotNull UUID> groupIds,
        @NotEmpty Set<@NotNull UUID> lecturerIds,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        LocalDate dateFrom,
        @Valid ClassSlotDTO slot
) {
}
