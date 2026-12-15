package com.gakkomobile.schedule.studies;

import com.gakkomobile.common.exception.ExceptionErrorConstants;
import com.gakkomobile.common.exception.ResourceNotFoundException;
import com.gakkomobile.schedule.studies.dto.StudiesResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StudiesService {
    private final StudiesRepository studiesRepository;
    private final StudiesMapper studiesMapper;

    public StudiesEntity getById(UUID id) {
        return studiesRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ExceptionErrorConstants.STUDIES_NOT_FOUND.formatted(id)
                ));
    }

    @Transactional(readOnly = true)
    public Page<StudiesResponseDTO> getAll(Pageable pageable) {
        return studiesRepository.findAll(pageable).map(studiesMapper::toDto);
    }
}
