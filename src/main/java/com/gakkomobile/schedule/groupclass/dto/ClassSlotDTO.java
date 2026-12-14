package com.gakkomobile.schedule.groupclass.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ClassSlotDTO(
        @NotNull UUID id,
        @NotNull @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}", message = "must be a date in the yyyy-MM-dd format") String date,
        @Size(max = 100) String msTeamsCode
) {
}
