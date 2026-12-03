package com.gakkomobile.academicgroup;

import com.gakkomobile.academicgroup.dto.AcademicGroupEntryResponseDTO;
import com.gakkomobile.groupmembership.GroupMembershipEntity;
import com.gakkomobile.semester.SemesterEntity;
import com.gakkomobile.studies.StudiesEntity;
import com.gakkomobile.user.Role;
import com.gakkomobile.user.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AcademicGroupMapperTest {

    private final AcademicGroupMapper mapper = Mappers.getMapper(AcademicGroupMapper.class);

    private AcademicGroupEntity group;

    @BeforeEach
    void setUp() {
        StudiesEntity studies = new StudiesEntity();
        studies.setName("Computer Science");

        SemesterEntity semester = new SemesterEntity();
        semester.setName("Semester 1");

        group = new AcademicGroupEntity();
        group.setId(UUID.randomUUID());
        group.setName("WIs I.1");
        group.setAcademicYear("2026/2027");
        group.setStudies(studies);
        group.setSemester(semester);
    }

    @Test
    void toDto_shouldMapIdentifyingFields() {
        // when
        AcademicGroupEntryResponseDTO dto = mapper.toDto(group);

        // then
        assertThat(dto.id()).isEqualTo(group.getId());
        assertThat(dto.name()).isEqualTo("WIs I.1");
        assertThat(dto.academicYear()).isEqualTo("2026/2027");
        assertThat(dto.studiesName()).isEqualTo("Computer Science");
        assertThat(dto.semesterName()).isEqualTo("Semester 1");
    }

    @Test
    void toDto_shouldCountRegularAndItnStudents() {
        // given
        addMember(Role.STUDENT, false);
        addMember(Role.STUDENT, false);
        addMember(Role.STUDENT, true);

        // when
        AcademicGroupEntryResponseDTO dto = mapper.toDto(group);

        // then
        assertThat(dto.regularStudentsNum()).isEqualTo(2);
        assertThat(dto.itnStudentsNum()).isEqualTo(1);
    }

    @Test
    void toDto_shouldIgnoreMembersThatAreNotStudents() {
        // given
        addMember(Role.STUDENT, false);
        addMember(Role.LECTURER, false);
        addMember(Role.EMPLOYEE, true);
        addMember(Role.ADMIN, true);

        // when
        AcademicGroupEntryResponseDTO dto = mapper.toDto(group);

        // then
        assertThat(dto.regularStudentsNum()).isEqualTo(1);
        assertThat(dto.itnStudentsNum()).isZero();
    }

    @Test
    void toDto_shouldReturnZeroCounts_whenGroupHasNoMembers() {
        // when
        AcademicGroupEntryResponseDTO dto = mapper.toDto(group);

        // then
        assertThat(dto.regularStudentsNum()).isZero();
        assertThat(dto.itnStudentsNum()).isZero();
    }

    @Test
    void countStudents_shouldReturnZero_whenGroupOrMembershipsAreMissing() {
        // given
        group.setMemberships(null);

        // when and then
        assertThat(mapper.countRegularStudents(null)).isZero();
        assertThat(mapper.countItnStudents(null)).isZero();
        assertThat(mapper.countRegularStudents(group)).isZero();
        assertThat(mapper.countItnStudents(group)).isZero();
    }

    private void addMember(Role role, boolean itn) {
        UserEntity user = new UserEntity();
        user.setRole(role);
        group.getMemberships().add(new GroupMembershipEntity(user, group, itn));
    }
}
