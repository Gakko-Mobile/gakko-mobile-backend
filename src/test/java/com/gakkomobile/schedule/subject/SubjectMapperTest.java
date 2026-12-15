package com.gakkomobile.schedule.subject;

import com.gakkomobile.schedule.subject.dto.SubjectResponseDTO;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SubjectMapperTest {

    private final SubjectMapper mapper = Mappers.getMapper(SubjectMapper.class);

    @Test
    void toDto_shouldMapIdCodeNameAndType() {
        // given
        SubjectEntity subject = new SubjectEntity();
        subject.setId(UUID.randomUUID());
        subject.setCode("ENG");
        subject.setName("English B22");
        subject.setType(SubjectType.LANGUAGE_COURSE);

        // when
        SubjectResponseDTO dto = mapper.toDto(subject);

        // then
        assertThat(dto).isEqualTo(new SubjectResponseDTO(
                subject.getId(), "ENG", "English B22", SubjectType.LANGUAGE_COURSE));
    }
}
