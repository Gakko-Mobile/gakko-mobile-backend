package com.gakkomobile.semester.dto;

import java.util.UUID;

public record SemesterResponseDTO(
        UUID id,
        String name
) {
}
