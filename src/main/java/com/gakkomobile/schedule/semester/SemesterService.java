package com.gakkomobile.schedule.semester;

import com.gakkomobile.common.exception.ExceptionErrorConstants;
import com.gakkomobile.common.exception.ResourceNotFoundException;
import com.gakkomobile.schedule.semester.dto.SemesterResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SemesterService {
    private final SemesterRepository semesterRepository;
    private final SemesterMapper semesterMapper;

    @Transactional(readOnly = true)
    public Page<SemesterResponseDTO> getAll(Pageable pageable) {
        return semesterRepository.findAll(pageable).map(semesterMapper::toDto);
    }

    public SemesterEntity getById(UUID id) {
        return semesterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ExceptionErrorConstants.SEMESTER_NOT_FOUND.formatted(id)
                ));
    }
}
