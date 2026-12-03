package com.gakkomobile.building.dto;

import java.util.UUID;

public record BuildingEntryResponseDTO(
        UUID id,
        String name
) {
}
