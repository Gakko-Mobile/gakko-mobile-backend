package com.gakkomobile.subject.dto;

import com.gakkomobile.subject.SubjectType;

import java.util.UUID;

public record SubjectResponseDTO(
        UUID id,
        String code,
        String name,
        SubjectType type
) {
}
