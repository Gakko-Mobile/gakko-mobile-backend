package com.gakkomobile.schedule.academicgroup;

import com.gakkomobile.schedule.academicgroup.dto.AcademicGroupEntryResponseDTO;
import com.gakkomobile.schedule.academicgroup.exception.AcademicGroupNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AcademicGroupService {
    private final AcademicGroupRepository academicGroupRepository;
    private final AcademicGroupMapper academicGroupMapper;

    @Transactional(readOnly = true)
    public Page<AcademicGroupEntryResponseDTO> searchGroups(
            UUID studiesId,
            String academicYear,
            UUID semesterId,
            Pageable pageable
    ) {
        return academicGroupRepository
                .searchByStudiesIdAndAcademicYearAndSemesterId(studiesId, academicYear, semesterId, pageable)
                .map(academicGroupMapper::toDto);
    }

    public boolean existsById(UUID id) {
        return academicGroupRepository.existsById(id);
    }

    public Set<AcademicGroupEntity> getAllByIds(Set<UUID> ids) {
        Set<AcademicGroupEntity> groups = academicGroupRepository.findAllByIdIn(ids);

        if (groups.size() != ids.size()) {
            throw new AcademicGroupNotFoundException();
        }

        return groups;
    }
}
