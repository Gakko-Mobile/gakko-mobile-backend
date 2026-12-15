package com.gakkomobile.schedule.subject.dto;

import com.gakkomobile.schedule.subject.SubjectType;

import java.util.UUID;

public record SubjectResponseDTO(
        UUID id,
        String code,
        String name,
        SubjectType type
) {
}
