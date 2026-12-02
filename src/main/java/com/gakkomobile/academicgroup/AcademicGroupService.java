package com.gakkomobile.academicgroup;

import com.gakkomobile.academicgroup.dto.AcademicGroupIdentifiersResponseDTO;
import com.gakkomobile.academicgroup.exception.AcademicGroupNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AcademicGroupService {
    private final AcademicGroupRepository academicGroupRepository;
    private final AcademicGroupMapper academicGroupMapper;

    public List<AcademicGroupIdentifiersResponseDTO> searchGroupIdentifiers(
            String studiesName,
            String academicYear
    ) {
        return academicGroupRepository
                .findAllByStudies_NameAndAcademicYear(studiesName, academicYear)
                .stream()
                .map(academicGroupMapper::toDto)
                .toList();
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