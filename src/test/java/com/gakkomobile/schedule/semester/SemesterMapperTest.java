package com.gakkomobile.schedule.semester;

import com.gakkomobile.schedule.semester.dto.SemesterResponseDTO;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SemesterMapperTest {

    private final SemesterMapper mapper = Mappers.getMapper(SemesterMapper.class);

    @Test
    void toDto_shouldMapIdAndName() {
        // given
        SemesterEntity semester = new SemesterEntity();
        semester.setId(UUID.randomUUID());
        semester.setName("Semester 1");

        // when and then
        assertThat(mapper.toDto(semester))
                .isEqualTo(new SemesterResponseDTO(semester.getId(), "Semester 1"));
    }
}
