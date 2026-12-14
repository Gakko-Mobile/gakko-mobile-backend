package com.gakkomobile.schedule.studies;

import com.gakkomobile.common.exception.ExceptionErrorConstants;
import com.gakkomobile.common.exception.ResourceNotFoundException;
import com.gakkomobile.schedule.studies.dto.StudiesResponseDTO;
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
class StudiesServiceTest {

    @Mock
    private StudiesRepository studiesRepository;

    @Mock
    private StudiesMapper studiesMapper;

    @InjectMocks
    private StudiesService studiesService;

    @Test
    void getAll_ShouldReturnMappedPage_WhenStudiesExist() {
        // given
        Pageable pageable = PageRequest.of(0, 20);
        StudiesEntity study1 = new StudiesEntity();
        study1.setId(UUID.randomUUID());
        study1.setName("Computer Science - Web Development");

        StudiesEntity study2 = new StudiesEntity();
        study2.setId(UUID.randomUUID());
        study2.setName("New Media Arts - Graphic Design");

        StudiesResponseDTO dto1 = new StudiesResponseDTO(study1.getId(), study1.getName());
        StudiesResponseDTO dto2 = new StudiesResponseDTO(study2.getId(), study2.getName());

        when(studiesRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(study1, study2)));
        when(studiesMapper.toDto(study1)).thenReturn(dto1);
        when(studiesMapper.toDto(study2)).thenReturn(dto2);

        // when
        Page<StudiesResponseDTO> result = studiesService.getAll(pageable);

        // then
        assertThat(result.getContent()).containsExactly(dto1, dto2);
        verify(studiesRepository).findAll(pageable);
    }

    @Test
    void getAll_ShouldReturnEmptyPage_WhenNoStudiesExist() {
        // given
        Pageable pageable = PageRequest.of(0, 20);
        when(studiesRepository.findAll(pageable)).thenReturn(Page.empty(pageable));

        // when
        Page<StudiesResponseDTO> result = studiesService.getAll(pageable);

        // then
        assertThat(result).isEmpty();
        verifyNoInteractions(studiesMapper);
    }

    @Test
    void getById_ShouldReturnStudies_WhenItExists() {
        // given
        UUID id = UUID.randomUUID();
        StudiesEntity studies = new StudiesEntity();
        when(studiesRepository.findById(id)).thenReturn(Optional.of(studies));

        // when and then
        assertThat(studiesService.getById(id)).isSameAs(studies);
    }

    @Test
    void getById_ShouldThrowResourceNotFound_WhenItDoesNotExist() {
        // given
        UUID id = UUID.randomUUID();
        when(studiesRepository.findById(id)).thenReturn(Optional.empty());

        // when and then
        assertThatThrownBy(() -> studiesService.getById(id))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(ExceptionErrorConstants.STUDIES_NOT_FOUND.formatted(id));
    }
}
