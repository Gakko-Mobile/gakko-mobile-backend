package com.gakkomobile.schedule.subject;

import com.gakkomobile.common.exception.ExceptionErrorConstants;
import com.gakkomobile.common.exception.ResourceNotFoundException;
import com.gakkomobile.schedule.subject.dto.SubjectResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SubjectService {
    private final SubjectRepository subjectRepository;
    private final SubjectMapper subjectMapper;

    public SubjectEntity getById(UUID id) {
        return subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ExceptionErrorConstants.SUBJECT_NOT_FOUND.formatted(id)
                ));
    }

    @Transactional(readOnly = true)
    public Page<SubjectResponseDTO> searchSubjects(String nameOrCodeSearch, Pageable pageable) {
        return subjectRepository.searchByNameOrCode(nameOrCodeSearch, pageable)
                .map(subjectMapper::toDto);
    }
}
