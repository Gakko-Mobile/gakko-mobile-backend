package com.gakkomobile.schedule.building;

import com.gakkomobile.schedule.building.dto.BuildingEntryResponseDTO;
import com.gakkomobile.common.exception.ExceptionErrorConstants;
import com.gakkomobile.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BuildingService {
    private final BuildingRepository buildingRepository;
    private final BuildingMapper buildingMapper;

    public BuildingEntity getById(UUID id) {

        return buildingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ExceptionErrorConstants.BUILDING_NOT_FOUND.formatted(id)
                ));
    }

    @Transactional(readOnly = true)
    public Page<BuildingEntryResponseDTO> getAll(Pageable pageable) {

        return buildingRepository.findAllByOrderByNameAsc(pageable)
                .map(buildingMapper::toDto);
    }
}
