package com.gakkomobile.schedule.room;

import com.gakkomobile.common.exception.ExceptionErrorConstants;
import com.gakkomobile.common.exception.ResourceNotFoundException;
import com.gakkomobile.schedule.room.dto.RoomEntryResponseDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private RoomMapper roomMapper;

    @InjectMocks
    private RoomService roomService;

    @Test
    void getById_shouldReturnRoom_whenItExists() {
        // given
        UUID id = UUID.randomUUID();
        RoomEntity room = new RoomEntity();
        when(roomRepository.findById(id)).thenReturn(Optional.of(room));

        // when and then
        assertThat(roomService.getById(id)).isSameAs(room);
    }

    @Test
    void getById_shouldThrowResourceNotFound_whenItDoesNotExist() {
        // given
        UUID id = UUID.randomUUID();
        when(roomRepository.findById(id)).thenReturn(Optional.empty());

        // when and then
        assertThatThrownBy(() -> roomService.getById(id))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(ExceptionErrorConstants.ROOM_NOT_FOUND.formatted(id));
    }

    @Test
    void searchRooms_shouldMapRoomsOfBuildingInRepositoryOrder() {
        // given
        UUID buildingId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 20);
        RoomEntity first = new RoomEntity();
        RoomEntity second = new RoomEntity();
        RoomEntryResponseDTO firstDto = new RoomEntryResponseDTO(UUID.randomUUID(), "Main", "A1");
        RoomEntryResponseDTO secondDto = new RoomEntryResponseDTO(UUID.randomUUID(), "Main", "A2");

        when(roomRepository.findAllByBuildingId(buildingId, pageable))
                .thenReturn(new PageImpl<>(List.of(first, second)));
        when(roomMapper.toDto(first)).thenReturn(firstDto);
        when(roomMapper.toDto(second)).thenReturn(secondDto);

        // when and then
        assertThat(roomService.searchRooms(buildingId, pageable).getContent())
                .containsExactly(firstDto, secondDto);
    }

    @Test
    void searchRooms_shouldReturnEmptyPage_whenBuildingHasNoRooms() {
        // given
        UUID buildingId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 20);
        when(roomRepository.findAllByBuildingId(buildingId, pageable)).thenReturn(Page.empty(pageable));

        // when and then
        assertThat(roomService.searchRooms(buildingId, pageable)).isEmpty();
        verifyNoInteractions(roomMapper);
    }

    @Test
    void searchRooms_shouldReturnRoomsOfAllBuildings_whenBuildingIdIsNotProvided() {
        // given
        Pageable pageable = PageRequest.of(0, 20);
        RoomEntity first = new RoomEntity();
        RoomEntity second = new RoomEntity();
        RoomEntryResponseDTO firstDto = new RoomEntryResponseDTO(UUID.randomUUID(), "Library", "Lab 1");
        RoomEntryResponseDTO secondDto = new RoomEntryResponseDTO(UUID.randomUUID(), "Main", "Aula A");

        when(roomRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(first, second)));
        when(roomMapper.toDto(first)).thenReturn(firstDto);
        when(roomMapper.toDto(second)).thenReturn(secondDto);

        // when
        Page<RoomEntryResponseDTO> result = roomService.searchRooms(null, pageable);

        // then
        assertThat(result.getContent()).containsExactly(firstDto, secondDto);
        verify(roomRepository, never()).findAllByBuildingId(any(), any());
    }
}
