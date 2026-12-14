package com.gakkomobile.schedule.groupclass.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateClassSlotRequestDTO(
        @NotNull LocalDate classDate,
        @Size(max = 100) String msTeamsCode
) {
}
