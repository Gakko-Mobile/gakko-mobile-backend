package com.gakkomobile.schedule.groupclass;

import com.gakkomobile.schedule.academicgroup.AcademicGroupEntity;
import com.gakkomobile.schedule.building.BuildingEntity;
import com.gakkomobile.schedule.groupclass.dto.ClassSlotDTO;
import com.gakkomobile.schedule.groupclass.dto.GroupClassEntryResponseDTO;
import com.gakkomobile.schedule.groupclass.dto.GroupClassResponseDTO;
import com.gakkomobile.schedule.academicgroup.GroupMembershipEntity;
import com.gakkomobile.schedule.room.RoomEntity;
import com.gakkomobile.schedule.subject.SubjectEntity;
import com.gakkomobile.schedule.subject.SubjectType;
import com.gakkomobile.security.user.Role;
import com.gakkomobile.security.user.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class GroupClassMapperTest {

    private final GroupClassMapper mapper = Mappers.getMapper(GroupClassMapper.class);

    private GroupClassEntity groupClass;

    @BeforeEach
    void setUp() {
        BuildingEntity building = new BuildingEntity();
        building.setName("Main Campus");

        RoomEntity room = new RoomEntity();
        room.setName("Aula A");
        room.setBuilding(building);

        SubjectEntity subject = new SubjectEntity();
        subject.setName("English B22");
        subject.setCode("ENG");
        subject.setType(SubjectType.LANGUAGE_COURSE);

        AcademicGroupEntity group1 = groupWithStudents("WIs I.1", 2, 1);
        AcademicGroupEntity group2 = groupWithStudents("WIs I.2", 0, 1);

        groupClass = new GroupClassEntity();
        groupClass.setSubject(subject);
        groupClass.setRoom(room);
        groupClass.setGroups(new HashSet<>(Set.of(group1, group2)));
        groupClass.setLecturers(new HashSet<>(Set.of(
                lecturer("Jan", "Kowalski"), lecturer("Anna", "Nowak"))));
        groupClass.setStartTime(LocalTime.of(8, 15));
        groupClass.setEndTime(LocalTime.of(9, 45));
    }

    // ---------------------------------------------------------------- toDto(groupClass)

    @Test
    void toDto_shouldMapAllFieldsOfTheClassAndItsSlots() {
        // given
        UUID groupClassId = UUID.randomUUID();
        groupClass.setId(groupClassId);
        groupClass.setOneTime(true);
        ClassSlotEntity later = slot(LocalDate.of(2026, 12, 14), null);
        ClassSlotEntity earlier = slot(LocalDate.of(2026, 12, 7), "teams-1");
        groupClass.getSlots().add(later);
        groupClass.getSlots().add(earlier);

        // when
        GroupClassResponseDTO dto = mapper.toDto(groupClass);

        // then
        assertThat(dto.id()).isEqualTo(groupClassId);
        assertThat(dto.oneTime()).isTrue();
        assertThat(dto.subjectName()).isEqualTo("English B22");
        assertThat(dto.subjectCode()).isEqualTo("ENG");
        assertThat(dto.classType()).isEqualTo("language course");
        assertThat(dto.building()).isEqualTo("Main Campus");
        assertThat(dto.room()).isEqualTo("Aula A");
        assertThat(dto.startTime()).isEqualTo("08:15");
        assertThat(dto.endTime()).isEqualTo("09:45");
        assertThat(dto.durationInMins()).isEqualTo(90);
        assertThat(dto.groups()).containsExactlyInAnyOrder("WIs I.1", "WIs I.2");
        assertThat(dto.lecturers()).containsExactlyInAnyOrder("Kowalski Jan", "Nowak Anna");
        assertThat(dto.regularStudentsNum()).isEqualTo(2);
        assertThat(dto.itnStudentsNum()).isEqualTo(2);
        assertThat(dto.slots()).containsExactly(
                new ClassSlotDTO(earlier.getId(), "2026-12-07", "teams-1"),
                new ClassSlotDTO(later.getId(), "2026-12-14", null)
        );
    }

    @Test
    void toDto_shouldReturnNoSlots_whenClassHasNone() {
        // when
        GroupClassResponseDTO dto = mapper.toDto(groupClass);

        // then
        assertThat(dto.oneTime()).isFalse();
        assertThat(dto.slots()).isEmpty();
    }

    @Test
    void toDto_shouldReturnNoLecturers_whenNoneAreAssigned() {
        // given
        groupClass.setLecturers(new HashSet<>());

        // when and then
        assertThat(mapper.toDto(groupClass).lecturers()).isEmpty();
    }

    // ---------------------------------------------------------------- toEntryDto

    @Test
    void toEntryDto_shouldMapSlotAndGroupClassIdsAndClassFields() {
        // given
        UUID groupClassId = UUID.randomUUID();
        UUID slotId = UUID.randomUUID();
        groupClass.setId(groupClassId);
        groupClass.setOneTime(true);
        ClassSlotEntity slot = slot(LocalDate.of(2026, 10, 3), "teams-123");
        slot.setId(slotId);

        // when
        GroupClassEntryResponseDTO dto = mapper.toEntryDto(slot);

        // then
        assertThat(dto.id()).isEqualTo(slotId);
        assertThat(dto.groupClassId()).isEqualTo(groupClassId);
        assertThat(dto.oneTime()).isTrue();
        assertThat(dto.startTime()).isEqualTo("08:15");
        assertThat(dto.endTime()).isEqualTo("09:45");
        assertThat(dto.subjectName()).isEqualTo("English B22");
        assertThat(dto.subjectCode()).isEqualTo("ENG");
        assertThat(dto.classType()).isEqualTo("language course");
        assertThat(dto.room()).isEqualTo("Aula A");
        assertThat(dto.building()).isEqualTo("Main Campus");
        assertThat(dto.lecturers()).containsExactlyInAnyOrder("Kowalski Jan", "Nowak Anna");
    }

    @Test
    void toEntryDto_shouldReturnEmptyLecturers_whenClassHasNone() {
        // given
        groupClass.setLecturers(new HashSet<>());

        // when
        GroupClassEntryResponseDTO dto = mapper.toEntryDto(slot(LocalDate.of(2026, 10, 3), null));

        // then
        assertThat(dto.lecturers()).isEmpty();
    }


    // ---------------------------------------------------------------- default helpers

    @Test
    void formatClassType_shouldLowercaseAndReplaceUnderscores() {
        // when and then
        assertThat(mapper.formatClassType(SubjectType.DIPLOMA_PROJECT)).isEqualTo("diploma project");
        assertThat(mapper.formatClassType(SubjectType.LECTURE)).isEqualTo("lecture");
        assertThat(mapper.formatClassType(null)).isNull();
    }

    @Test
    void toTimeString_shouldFormatAsHoursAndMinutes() {
        // when and then
        assertThat(mapper.toTimeString(LocalTime.of(8, 5, 30))).isEqualTo("08:05");
        assertThat(mapper.toTimeString(null)).isNull();
    }

    @Test
    void toDateString_shouldUseIsoFormat() {
        // when and then
        assertThat(mapper.toDateString(LocalDate.of(2026, 1, 2))).isEqualTo("2026-01-02");
        assertThat(mapper.toDateString(null)).isNull();
    }

    @Test
    void calculateDuration_shouldReturnMinutesBetweenStartAndEnd() {
        // when and then
        assertThat(mapper.calculateDuration(groupClass)).isEqualTo(90);
        assertThat(mapper.calculateDuration(null)).isZero();

        groupClass.setEndTime(null);
        assertThat(mapper.calculateDuration(groupClass)).isZero();
    }

    @Test
    void countStudents_shouldIgnoreNonStudentMembers() {
        // given
        AcademicGroupEntity group = new AcademicGroupEntity();
        group.setName("Legacy");
        group.getMemberships().add(membership(user(Role.STUDENT), group, false));
        group.getMemberships().add(membership(user(Role.LECTURER), group, false));
        group.getMemberships().add(membership(user(Role.EMPLOYEE), group, true));
        groupClass.setGroups(new HashSet<>(Set.of(group)));

        // when and then
        assertThat(mapper.countRegularStudents(groupClass)).isEqualTo(1);
        assertThat(mapper.countItnStudents(groupClass)).isZero();
    }

    @Test
    void countStudents_shouldReturnZero_whenGroupsAreMissing() {
        // given
        groupClass.setGroups(null);

        // when and then
        assertThat(mapper.countRegularStudents(groupClass)).isZero();
        assertThat(mapper.countItnStudents(groupClass)).isZero();
        assertThat(mapper.countRegularStudents(null)).isZero();
    }

    @Test
    void extractLecturers_shouldBeEmpty_whenEntityOrLecturersAreNull() {
        // when and then
        assertThat(mapper.extractLecturers(null)).isEmpty();

        groupClass.setLecturers(null);
        assertThat(mapper.extractLecturers(groupClass)).isEmpty();
    }

    @Test
    void toSortedSlotDtos_shouldHandleNull() {
        // when and then
        assertThat(mapper.toSortedSlotDtos(null)).isEqualTo(List.of());
    }

    // ---------------------------------------------------------------- helpers

    private ClassSlotEntity slot(LocalDate date, String msTeamsCode) {
        ClassSlotEntity slot = new ClassSlotEntity();
        slot.setId(UUID.randomUUID());
        slot.setGroupClass(groupClass);
        slot.setClassDate(date);
        slot.setMsTeamsCode(msTeamsCode);
        return slot;
    }

    private AcademicGroupEntity groupWithStudents(String name, int regular, int itn) {
        AcademicGroupEntity group = new AcademicGroupEntity();
        group.setName(name);
        for (int i = 0; i < regular; i++) {
            group.getMemberships().add(membership(user(Role.STUDENT), group, false));
        }
        for (int i = 0; i < itn; i++) {
            group.getMemberships().add(membership(user(Role.STUDENT), group, true));
        }
        return group;
    }

    private GroupMembershipEntity membership(UserEntity user, AcademicGroupEntity group, boolean itn) {
        return new GroupMembershipEntity(user, group, itn);
    }

    private UserEntity user(Role role) {
        UserEntity user = new UserEntity();
        user.setRole(role);
        return user;
    }

    private UserEntity lecturer(String firstName, String lastName) {
        UserEntity lecturer = user(Role.LECTURER);
        lecturer.setFirstName(firstName);
        lecturer.setLastName(lastName);
        return lecturer;
    }
}
