package com.gakkomobile.schedule.building;

import com.gakkomobile.schedule.building.dto.BuildingEntryResponseDTO;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BuildingMapperTest {

    private final BuildingMapper mapper = Mappers.getMapper(BuildingMapper.class);

    @Test
    void toDto_shouldMapIdAndName() {
        // given
        BuildingEntity building = new BuildingEntity();
        building.setId(UUID.randomUUID());
        building.setName("Main Campus");

        // when and then
        assertThat(mapper.toDto(building))
                .isEqualTo(new BuildingEntryResponseDTO(building.getId(), "Main Campus"));
    }
}
