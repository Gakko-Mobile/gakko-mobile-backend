package com.gakkomobile.schedule.room;

import com.gakkomobile.schedule.room.dto.RoomEntryResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("api/v1/rooms")
@RequiredArgsConstructor
public class RoomController {
    private final RoomService roomService;

    @GetMapping
    public ResponseEntity<Page<RoomEntryResponseDTO>> searchRooms(
            @RequestParam(name = "buildingId", required = false) UUID buildingId,
            @PageableDefault(size = 20, sort = {"building.name", "name"}) Pageable pageable
    ) {
        return ResponseEntity.ok(roomService.searchRooms(buildingId, pageable));
    }
}
