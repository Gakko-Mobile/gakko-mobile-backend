package com.gakkomobile.schedule.academicgroup;

import com.gakkomobile.schedule.academicgroup.dto.AcademicGroupEntryResponseDTO;
import com.gakkomobile.schedule.academicgroup.exception.AcademicGroupNotFoundException;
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
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AcademicGroupServiceTest {

    @Mock
    private AcademicGroupRepository academicGroupRepository;

    @Mock
    private AcademicGroupMapper academicGroupMapper;

    @InjectMocks
    private AcademicGroupService academicGroupService;

    @Test
    void searchGroups_ShouldReturnMappedPage_WhenGroupsFound() {
        // given
        UUID studiesId = UUID.randomUUID();
        UUID semesterId = UUID.randomUUID();
        String studiesName = "Computer Science - Web Development";
        String academicYear = "2026/2027";
        String semesterName = "Semester 1";
        Pageable pageable = PageRequest.of(0, 20);

        AcademicGroupEntity group1 = new AcademicGroupEntity();
        group1.setId(UUID.randomUUID());
        group1.setName("WIs I.1");

        AcademicGroupEntity group2 = new AcademicGroupEntity();
        group2.setId(UUID.randomUUID());
        group2.setName("WIs I.2");

        AcademicGroupEntryResponseDTO dto1 = new AcademicGroupEntryResponseDTO(
                group1.getId(), studiesName, academicYear, semesterName, group1.getName(), 25, 3);
        AcademicGroupEntryResponseDTO dto2 = new AcademicGroupEntryResponseDTO(
                group2.getId(), studiesName, academicYear, semesterName, group2.getName(), 0, 0);

        when(academicGroupRepository.searchByStudiesIdAndAcademicYearAndSemesterId(
                studiesId, academicYear, semesterId, pageable))
                .thenReturn(new PageImpl<>(List.of(group1, group2)));
        when(academicGroupMapper.toDto(group1)).thenReturn(dto1);
        when(academicGroupMapper.toDto(group2)).thenReturn(dto2);

        // when
        Page<AcademicGroupEntryResponseDTO> result =
                academicGroupService.searchGroups(studiesId, academicYear, semesterId, pageable);

        // then
        assertThat(result.getContent()).containsExactly(dto1, dto2);
        verify(academicGroupRepository)
                .searchByStudiesIdAndAcademicYearAndSemesterId(studiesId, academicYear, semesterId, pageable);
    }

    @Test
    void searchGroups_ShouldPassNullsToRepository_WhenNoFilterIsProvided() {
        // given
        Pageable pageable = PageRequest.of(0, 20);
        AcademicGroupEntity group = new AcademicGroupEntity();
        AcademicGroupEntryResponseDTO dto = new AcademicGroupEntryResponseDTO(
                UUID.randomUUID(), "Studies", "2026/2027", "Semester 2", "WIs I.1", 10, 2);

        when(academicGroupRepository.searchByStudiesIdAndAcademicYearAndSemesterId(null, null, null, pageable))
                .thenReturn(new PageImpl<>(List.of(group)));
        when(academicGroupMapper.toDto(group)).thenReturn(dto);

        // when
        Page<AcademicGroupEntryResponseDTO> result =
                academicGroupService.searchGroups(null, null, null, pageable);

        // then
        assertThat(result.getContent()).containsExactly(dto);
    }

    @Test
    void searchGroups_ShouldReturnEmptyPage_WhenNoGroupsFound() {
        // given
        UUID studiesId = UUID.randomUUID();
        String academicYear = "2099/2100";
        Pageable pageable = PageRequest.of(0, 20);

        when(academicGroupRepository.searchByStudiesIdAndAcademicYearAndSemesterId(
                studiesId, academicYear, null, pageable))
                .thenReturn(Page.empty(pageable));

        // when
        Page<AcademicGroupEntryResponseDTO> result =
                academicGroupService.searchGroups(studiesId, academicYear, null, pageable);

        // then
        assertThat(result).isEmpty();
        verifyNoInteractions(academicGroupMapper);
    }

    @Test
    void getAllByIds_ShouldReturnGroups_WhenAllIdsExist() {
        // given
        AcademicGroupEntity group1 = new AcademicGroupEntity();
        group1.setId(UUID.randomUUID());
        AcademicGroupEntity group2 = new AcademicGroupEntity();
        group2.setId(UUID.randomUUID());
        Set<UUID> ids = Set.of(group1.getId(), group2.getId());

        when(academicGroupRepository.findAllByIdIn(ids)).thenReturn(Set.of(group1, group2));

        // when
        Set<AcademicGroupEntity> result = academicGroupService.getAllByIds(ids);

        // then
        assertThat(result).containsExactlyInAnyOrder(group1, group2);
    }

    @Test
    void getAllByIds_ShouldThrowAcademicGroupNotFound_WhenAnyIdIsMissing() {
        // given
        AcademicGroupEntity existing = new AcademicGroupEntity();
        existing.setId(UUID.randomUUID());
        Set<UUID> ids = Set.of(existing.getId(), UUID.randomUUID());

        when(academicGroupRepository.findAllByIdIn(ids)).thenReturn(Set.of(existing));

        // when and then
        assertThatThrownBy(() -> academicGroupService.getAllByIds(ids))
                .isInstanceOf(AcademicGroupNotFoundException.class);
    }
}
