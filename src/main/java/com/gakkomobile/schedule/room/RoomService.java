package com.gakkomobile.schedule.room;

import com.gakkomobile.common.exception.ExceptionErrorConstants;
import com.gakkomobile.common.exception.ResourceNotFoundException;
import com.gakkomobile.schedule.room.dto.RoomEntryResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RoomService {
    private final RoomRepository roomRepository;
    private final RoomMapper roomMapper;

    public RoomEntity getById(UUID id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ExceptionErrorConstants.ROOM_NOT_FOUND.formatted(id)
                ));
    }

    @Transactional(readOnly = true)
    public Page<RoomEntryResponseDTO> searchRooms(UUID buildingId, Pageable pageable) {
        Page<RoomEntity> rooms = Objects.isNull(buildingId)
                ? roomRepository.findAll(pageable)
                : roomRepository.findAllByBuildingId(buildingId, pageable);

        return rooms.map(roomMapper::toDto);
    }
}
