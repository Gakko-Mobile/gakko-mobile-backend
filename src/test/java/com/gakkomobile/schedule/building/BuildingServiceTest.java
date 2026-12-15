package com.gakkomobile.schedule.building;

import com.gakkomobile.schedule.building.dto.BuildingEntryResponseDTO;
import com.gakkomobile.common.exception.ExceptionErrorConstants;
import com.gakkomobile.common.exception.ResourceNotFoundException;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BuildingServiceTest {

    @Mock
    private BuildingRepository buildingRepository;

    @Mock
    private BuildingMapper buildingMapper;

    @InjectMocks
    private BuildingService buildingService;

    @Test
    void getAll_shouldMapBuildingsInRepositoryOrder() {
        // given
        Pageable pageable = PageRequest.of(0, 20);
        BuildingEntity first = new BuildingEntity();
        BuildingEntity second = new BuildingEntity();
        BuildingEntryResponseDTO firstDto = new BuildingEntryResponseDTO(UUID.randomUUID(), "Building A");
        BuildingEntryResponseDTO secondDto = new BuildingEntryResponseDTO(UUID.randomUUID(), "Building B");

        when(buildingRepository.findAllByOrderByNameAsc(pageable))
                .thenReturn(new PageImpl<>(List.of(first, second)));
        when(buildingMapper.toDto(first)).thenReturn(firstDto);
        when(buildingMapper.toDto(second)).thenReturn(secondDto);

        // when and then
        assertThat(buildingService.getAll(pageable).getContent()).containsExactly(firstDto, secondDto);
    }

    @Test
    void getAll_shouldReturnEmptyPage_whenThereAreNoBuildings() {
        // given
        Pageable pageable = PageRequest.of(0, 20);
        when(buildingRepository.findAllByOrderByNameAsc(pageable)).thenReturn(Page.empty(pageable));

        // when and then
        assertThat(buildingService.getAll(pageable)).isEmpty();
        verifyNoInteractions(buildingMapper);
    }

    @Test
    void getById_shouldReturnBuilding_whenItExists() {
        // given
        UUID id = UUID.randomUUID();
        BuildingEntity building = new BuildingEntity();
        when(buildingRepository.findById(id)).thenReturn(Optional.of(building));

        // when and then
        assertThat(buildingService.getById(id)).isSameAs(building);
    }

    @Test
    void getById_shouldThrowResourceNotFound_whenItDoesNotExist() {
        // given
        UUID id = UUID.randomUUID();
        when(buildingRepository.findById(id)).thenReturn(Optional.empty());

        // when and then
        assertThatThrownBy(() -> buildingService.getById(id))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(ExceptionErrorConstants.BUILDING_NOT_FOUND.formatted(id));
    }
}
