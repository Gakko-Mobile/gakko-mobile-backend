package com.gakkomobile.schedule.room.dto;

import java.util.UUID;

public record RoomEntryResponseDTO(
        UUID id,
        String buildingName,
        String name
) {
}
