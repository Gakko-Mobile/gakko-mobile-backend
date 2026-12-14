package com.gakkomobile.security.user.dto;

import java.util.UUID;

public record UserEntryResponseDTO(
        UUID id,
        String email,
        String fullName,
        String index
) {
}
