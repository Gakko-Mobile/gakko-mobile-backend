package com.gakkomobile.schedule.semester;

import com.gakkomobile.common.exception.ExceptionErrorConstants;
import com.gakkomobile.common.exception.ResourceNotFoundException;
import com.gakkomobile.schedule.semester.dto.SemesterResponseDTO;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SemesterServiceTest {

    @Mock
    private SemesterRepository semesterRepository;

    @Mock
    private SemesterMapper semesterMapper;

    @InjectMocks
    private SemesterService semesterService;

    @Test
    void getAll_shouldMapPageOfSemesters() {
        // given
        Pageable pageable = PageRequest.of(1, 2);
        SemesterEntity first = new SemesterEntity();
        SemesterEntity second = new SemesterEntity();
        SemesterResponseDTO firstDto = new SemesterResponseDTO(UUID.randomUUID(), "Semester 3");
        SemesterResponseDTO secondDto = new SemesterResponseDTO(UUID.randomUUID(), "Semester 4");

        when(semesterRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(first, second), pageable, 7));
        when(semesterMapper.toDto(first)).thenReturn(firstDto);
        when(semesterMapper.toDto(second)).thenReturn(secondDto);

        // when
        Page<SemesterResponseDTO> result = semesterService.getAll(pageable);

        // then
        assertThat(result.getContent()).containsExactly(firstDto, secondDto);
        assertThat(result.getTotalElements()).isEqualTo(7);
        assertThat(result.getNumber()).isEqualTo(1);
        verify(semesterRepository).findAll(pageable);
    }

    @Test
    void getAll_shouldReturnEmptyPage_whenThereAreNoSemesters() {
        // given
        Pageable pageable = PageRequest.of(0, 20);
        when(semesterRepository.findAll(pageable)).thenReturn(Page.empty(pageable));

        // when
        Page<SemesterResponseDTO> result = semesterService.getAll(pageable);

        // then
        assertThat(result.getContent()).isEmpty();
        verifyNoInteractions(semesterMapper);
    }

    @Test
    void getById_shouldReturnSemester_whenItExists() {
        // given
        UUID id = UUID.randomUUID();
        SemesterEntity semester = new SemesterEntity();
        when(semesterRepository.findById(id)).thenReturn(Optional.of(semester));

        // when and then
        assertThat(semesterService.getById(id)).isSameAs(semester);
    }

    @Test
    void getById_shouldThrowResourceNotFound_whenItDoesNotExist() {
        // given
        UUID id = UUID.randomUUID();
        when(semesterRepository.findById(id)).thenReturn(Optional.empty());

        // when and then
        assertThatThrownBy(() -> semesterService.getById(id))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(ExceptionErrorConstants.SEMESTER_NOT_FOUND.formatted(id));
    }
}
