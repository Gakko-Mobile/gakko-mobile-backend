package com.gakkomobile.schedule.subject;

import com.gakkomobile.common.exception.ExceptionErrorConstants;
import com.gakkomobile.common.exception.ResourceNotFoundException;
import com.gakkomobile.schedule.subject.dto.SubjectResponseDTO;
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
class SubjectServiceTest {

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private SubjectMapper subjectMapper;

    @InjectMocks
    private SubjectService subjectService;

    @Test
    void getById_shouldReturnSubject_whenItExists() {
        // given
        UUID id = UUID.randomUUID();
        SubjectEntity subject = new SubjectEntity();
        when(subjectRepository.findById(id)).thenReturn(Optional.of(subject));

        // when and then
        assertThat(subjectService.getById(id)).isSameAs(subject);
    }

    @Test
    void getById_shouldThrowResourceNotFound_whenItDoesNotExist() {
        // given
        UUID id = UUID.randomUUID();
        when(subjectRepository.findById(id)).thenReturn(Optional.empty());

        // when and then
        assertThatThrownBy(() -> subjectService.getById(id))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(ExceptionErrorConstants.SUBJECT_NOT_FOUND.formatted(id));
    }

    @Test
    void searchSubjects_shouldQueryByNameOrCodeAndMapResults() {
        // given
        Pageable pageable = PageRequest.of(1, 5);
        SubjectEntity subject = new SubjectEntity();
        SubjectResponseDTO dto = new SubjectResponseDTO(
                UUID.randomUUID(), "ENG", "English B22", SubjectType.LANGUAGE_COURSE);

        when(subjectRepository.searchByNameOrCode("eng", pageable))
                .thenReturn(new PageImpl<>(List.of(subject)));
        when(subjectMapper.toDto(subject)).thenReturn(dto);

        // when
        Page<SubjectResponseDTO> result = subjectService.searchSubjects("eng", pageable);

        // then
        assertThat(result.getContent()).containsExactly(dto);
        verify(subjectRepository).searchByNameOrCode("eng", pageable);
    }

    @Test
    void searchSubjects_shouldReturnEmptyPage_whenNothingMatches() {
        // given
        Pageable pageable = PageRequest.of(0, 5);
        when(subjectRepository.searchByNameOrCode("zzz", pageable)).thenReturn(Page.empty(pageable));

        // when and then
        assertThat(subjectService.searchSubjects("zzz", pageable)).isEmpty();
        verifyNoInteractions(subjectMapper);
    }
}
