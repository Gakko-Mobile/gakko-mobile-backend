package com.gakkomobile.schedule.groupclass;

import com.gakkomobile.schedule.academicgroup.AcademicGroupEntity;
import com.gakkomobile.schedule.academicgroup.AcademicGroupService;
import com.gakkomobile.schedule.academicgroup.exception.AcademicGroupNotFoundException;
import com.gakkomobile.schedule.building.BuildingService;
import com.gakkomobile.common.exception.ExceptionErrorConstants;
import com.gakkomobile.common.exception.ResourceNotFoundException;
import com.gakkomobile.schedule.groupclass.dto.ClassSlotDTO;
import com.gakkomobile.schedule.groupclass.dto.CreateClassSlotRequestDTO;
import com.gakkomobile.schedule.groupclass.dto.CreateGroupClassRequestDTO;
import com.gakkomobile.schedule.groupclass.dto.CreateScheduleRequestDTO;
import com.gakkomobile.schedule.groupclass.dto.GroupClassEntryResponseDTO;
import com.gakkomobile.schedule.groupclass.dto.GroupClassResponseDTO;
import com.gakkomobile.schedule.groupclass.dto.ScheduleGroupClassDTO;
import com.gakkomobile.schedule.groupclass.dto.UpdateGroupClassRequestDTO;
import com.gakkomobile.schedule.groupclass.exception.ClassSlotConflictException;
import com.gakkomobile.schedule.groupclass.exception.InvalidScheduleException;
import com.gakkomobile.schedule.room.RoomEntity;
import com.gakkomobile.schedule.room.RoomService;
import com.gakkomobile.schedule.semester.SemesterService;
import com.gakkomobile.schedule.studies.StudiesService;
import com.gakkomobile.schedule.subject.SubjectEntity;
import com.gakkomobile.schedule.subject.SubjectService;
import com.gakkomobile.schedule.subject.SubjectType;
import com.gakkomobile.security.user.UserEntity;
import com.gakkomobile.security.user.UserService;
import com.gakkomobile.security.user.exception.NotALecturerException;
import com.gakkomobile.security.user.exception.UserNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GroupClassServiceTest {

    private static final LocalTime START = LocalTime.of(8, 15);
    private static final LocalTime END = LocalTime.of(9, 45);

    @Mock
    private GroupClassRepository groupClassRepository;
    @Mock
    private ClassSlotRepository classSlotRepository;
    @Mock
    private AcademicGroupService academicGroupService;
    @Mock
    private GroupClassMapper groupClassMapper;
    @Mock
    private SubjectService subjectService;
    @Mock
    private RoomService roomService;
    @Mock
    private UserService userService;
    @Mock
    private BuildingService buildingService;
    @Mock
    private StudiesService studiesService;
    @Mock
    private SemesterService semesterService;

    @InjectMocks
    private GroupClassService groupClassService;

    @Captor
    private ArgumentCaptor<List<GroupClassEntity>> groupClassListCaptor;
    @Captor
    private ArgumentCaptor<GroupClassEntity> groupClassCaptor;
    @Captor
    private ArgumentCaptor<ClassSlotEntity> slotCaptor;
    @Captor
    private ArgumentCaptor<Pageable> pageableCaptor;

    private final UUID subjectId = UUID.randomUUID();
    private final UUID roomId = UUID.randomUUID();
    private final UUID groupId = UUID.randomUUID();
    private final UUID lecturerId = UUID.randomUUID();

    private final SubjectEntity subject = new SubjectEntity();
    private final RoomEntity room = new RoomEntity();
    private final Set<AcademicGroupEntity> groups = Set.of(new AcademicGroupEntity());
    private final Set<UserEntity> lecturers = Set.of(new UserEntity());

    // ---------------------------------------------------------------- searchGroupClasses

    @Nested
    class SearchGroupClasses {

        private final LocalDate startDate = LocalDate.of(2026, 10, 5);
        private final LocalDate endDate = LocalDate.of(2026, 10, 11);

    @Test
        void shouldReturnMappedPageWithFixedSortIgnoringClientSort() {
        // given
            GroupClassSearchCriteria criteria = criteria(null, null, null, null, null, null);
            ClassSlotEntity slot = new ClassSlotEntity();
            GroupClassEntryResponseDTO expectedDto = entryDto();
            Pageable clientPageable = PageRequest.of(2, 5, Sort.by("createdAt").descending());

            when(classSlotRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(slot), PageRequest.of(2, 5), 11));
            when(groupClassMapper.toEntryDto(slot)).thenReturn(expectedDto);

            // when
            Page<GroupClassEntryResponseDTO> result = groupClassService.searchGroupClasses(criteria, clientPageable);

            // then
            assertThat(result.getContent()).containsExactly(expectedDto);
            assertThat(result.getTotalElements()).isEqualTo(11);

            verify(classSlotRepository).findAll(any(Specification.class), pageableCaptor.capture());
            Pageable usedPageable = pageableCaptor.getValue();
            assertThat(usedPageable.getPageNumber()).isEqualTo(2);
            assertThat(usedPageable.getPageSize()).isEqualTo(5);
            assertThat(usedPageable.getSort()).isEqualTo(Sort.by("classDate", "groupClass.startTime", "id"));
        }

        @Test
        void shouldNotCheckExistenceOfFiltersThatAreNotProvided() {
            // given
            GroupClassSearchCriteria criteria = new GroupClassSearchCriteria(
                    startDate, endDate, null, null, null, Set.of(), Set.of(), null
            );

            when(classSlotRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(Page.empty());

            // when
            Page<GroupClassEntryResponseDTO> result = groupClassService.searchGroupClasses(criteria, PageRequest.of(0, 20));

            // then
            assertThat(result.getContent()).isEmpty();
            verifyNoInteractions(buildingService, studiesService, semesterService, academicGroupService, userService);
        }

        @Test
        void shouldCheckExistenceOfEveryProvidedFilter() {
            // given
            UUID buildingId = UUID.randomUUID();
            UUID studyId = UUID.randomUUID();
            UUID semesterId = UUID.randomUUID();
            Set<UUID> groupIds = Set.of(UUID.randomUUID(), UUID.randomUUID());
        String email = "danisa.novikova@gmail.com";
            GroupClassSearchCriteria criteria = new GroupClassSearchCriteria(
                    startDate, endDate, buildingId, studyId, semesterId, groupIds,
                    Set.of(SubjectType.LECTURE, SubjectType.TUTORIAL), email
            );

            when(classSlotRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(Page.empty());

            // when
            groupClassService.searchGroupClasses(criteria, PageRequest.of(0, 20));

            // then
            verify(buildingService).getById(buildingId);
            verify(studiesService).getById(studyId);
            verify(semesterService).getById(semesterId);
            verify(academicGroupService).getAllByIds(groupIds);
            verify(userService).existsByEmail(email);
        }

        @Test
        void shouldAcceptSingleDayRange() {
            // given
            GroupClassSearchCriteria criteria = new GroupClassSearchCriteria(
                    startDate, startDate, null, null, null, null, null, null
            );

            when(classSlotRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(Page.empty());

        // when
            Page<GroupClassEntryResponseDTO> result = groupClassService.searchGroupClasses(criteria, PageRequest.of(0, 20));

            // then
            assertThat(result.getContent()).isEmpty();
            verify(classSlotRepository).findAll(any(Specification.class), any(Pageable.class));
        }

        @Test
        void shouldAcceptMissingDates() {
            // given
            GroupClassSearchCriteria criteria = new GroupClassSearchCriteria(
                    null, null, null, null, null, null, null, null
            );
            GroupClassSearchCriteria onlyStart = new GroupClassSearchCriteria(
                    startDate, null, null, null, null, null, null, null
            );
            GroupClassSearchCriteria onlyEnd = new GroupClassSearchCriteria(
                    null, endDate, null, null, null, null, null, null
            );

            when(classSlotRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(Page.empty());

            // when
            groupClassService.searchGroupClasses(criteria, PageRequest.of(0, 20));
            groupClassService.searchGroupClasses(onlyStart, PageRequest.of(0, 20));
            groupClassService.searchGroupClasses(onlyEnd, PageRequest.of(0, 20));

        // then
            verify(classSlotRepository, times(3)).findAll(any(Specification.class), any(Pageable.class));
        }

        @Test
        void shouldThrow_whenEndDateIsBeforeStartDate() {
            // given
            GroupClassSearchCriteria criteria = new GroupClassSearchCriteria(
                    endDate, startDate, null, null, null, null, null, null
            );

            // when and then
            assertThatThrownBy(() -> groupClassService.searchGroupClasses(criteria, PageRequest.of(0, 20)))
                    .isInstanceOf(InvalidScheduleException.class)
                    .hasMessage(ExceptionErrorConstants.SCHEDULE_SEARCH_END_DATE_BEFORE_START_DATE
                            .formatted(startDate, endDate));

            verifyNoInteractions(classSlotRepository, groupClassMapper);
    }

    @Test
        void shouldThrow_whenBuildingNotFound() {
        // given
            UUID buildingId = UUID.randomUUID();
            GroupClassSearchCriteria criteria = criteria(buildingId, null, null, null, null, null);

            when(buildingService.getById(buildingId)).thenThrow(
                    new ResourceNotFoundException(ExceptionErrorConstants.BUILDING_NOT_FOUND.formatted(buildingId)));

        // when and then
            assertThatThrownBy(() -> groupClassService.searchGroupClasses(criteria, PageRequest.of(0, 20)))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage(ExceptionErrorConstants.BUILDING_NOT_FOUND.formatted(buildingId));

            verifyNoInteractions(classSlotRepository);
    }

    @Test
        void shouldThrow_whenStudyNotFound() {
        // given
            UUID studyId = UUID.randomUUID();
            GroupClassSearchCriteria criteria = criteria(null, studyId, null, null, null, null);

            when(studiesService.getById(studyId)).thenThrow(
                    new ResourceNotFoundException(ExceptionErrorConstants.STUDIES_NOT_FOUND.formatted(studyId)));

            // when and then
            assertThatThrownBy(() -> groupClassService.searchGroupClasses(criteria, PageRequest.of(0, 20)))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage(ExceptionErrorConstants.STUDIES_NOT_FOUND.formatted(studyId));

            verifyNoInteractions(classSlotRepository);
        }

        @Test
        void shouldThrow_whenSemesterNotFound() {
            // given
            UUID semesterId = UUID.randomUUID();
            GroupClassSearchCriteria criteria = criteria(null, null, semesterId, null, null, null);

            when(semesterService.getById(semesterId)).thenThrow(
                    new ResourceNotFoundException(ExceptionErrorConstants.SEMESTER_NOT_FOUND.formatted(semesterId)));

            // when and then
            assertThatThrownBy(() -> groupClassService.searchGroupClasses(criteria, PageRequest.of(0, 20)))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage(ExceptionErrorConstants.SEMESTER_NOT_FOUND.formatted(semesterId));

            verifyNoInteractions(classSlotRepository);
        }

        @Test
        void shouldThrow_whenGroupNotFound() {
            // given
            Set<UUID> groupIds = Set.of(groupId);
            GroupClassSearchCriteria criteria = criteria(null, null, null, groupIds, null, null);

            when(academicGroupService.getAllByIds(groupIds)).thenThrow(new AcademicGroupNotFoundException());

            // when and then
            assertThatThrownBy(() -> groupClassService.searchGroupClasses(criteria, PageRequest.of(0, 20)))
                    .isInstanceOf(AcademicGroupNotFoundException.class);

            verifyNoInteractions(classSlotRepository);
        }

        @Test
        void shouldThrow_whenUserNotFound() {
            // given
        String email = "unknown@gmail.com";
            GroupClassSearchCriteria criteria = criteria(null, null, null, null, null, email);

            doThrow(new UserNotFoundException()).when(userService).existsByEmail(email);

        // when and then
            assertThatThrownBy(() -> groupClassService.searchGroupClasses(criteria, PageRequest.of(0, 20)))
                .isInstanceOf(UserNotFoundException.class);

            verifyNoInteractions(classSlotRepository);
        }

        private GroupClassSearchCriteria criteria(
                UUID buildingId,
                UUID studyId,
                UUID semesterId,
                Set<UUID> groupIds,
                Set<SubjectType> classTypes,
                String userEmail
        ) {
            return new GroupClassSearchCriteria(
                    startDate, endDate, buildingId, studyId, semesterId, groupIds, classTypes, userEmail
            );
        }
    }

    // ---------------------------------------------------------------- getGroupClass

    @Nested
    class GetGroupClass {

    @Test
        void shouldReturnMappedGroupClass() {
        // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClass(classId, false, LocalDate.of(2026, 12, 7));
            GroupClassResponseDTO expectedDto = new GroupClassResponseDTO(
                    classId, 1, 1, "English B22", "ENG", "language course", false,
                    Set.of("WIs I.1"), Set.of("Kowalski Jan"), "Main Campus", "Aula A",
                    "08:15", "09:45", 90, List.of(new ClassSlotDTO(UUID.randomUUID(), "2026-12-07", "teams-1"))
            );

            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            when(groupClassMapper.toDto(existing)).thenReturn(expectedDto);

            // when
            GroupClassResponseDTO result = groupClassService.getGroupClass(classId);

            // then
            assertThat(result).isSameAs(expectedDto);
            verify(groupClassMapper).toDto(existing);
        }

        @Test
        void shouldThrowResourceNotFound_whenGroupClassDoesNotExist() {
            // given
            UUID classId = UUID.randomUUID();

            when(groupClassRepository.findById(classId)).thenReturn(Optional.empty());

            // when and then
            assertThatThrownBy(() -> groupClassService.getGroupClass(classId))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage(ExceptionErrorConstants.GROUP_CLASS_NOT_FOUND.formatted(classId));

            verifyNoInteractions(groupClassMapper);
        }
    }

    // ---------------------------------------------------------------- createSchedule

    @Nested
    class CreateSchedule {

        @Test
        void shouldCreateOneRecurringClassPerEntryWithWeeklySlots() {
            // given
            stubReferenceData();
            stubSaveAllAndMapper();
            // Monday 2026-11-23 .. Sunday 2026-12-13 -> 3 Mondays and 3 Thursdays
            CreateScheduleRequestDTO request = new CreateScheduleRequestDTO(
                    LocalDate.of(2026, 11, 23),
                    LocalDate.of(2026, 12, 13),
                    Set.of(
                            scheduleEntry(DayOfWeek.MONDAY, LocalTime.of(8, 15), LocalTime.of(9, 45)),
                            scheduleEntry(DayOfWeek.THURSDAY, LocalTime.of(13, 30), LocalTime.of(15, 0))
                    )
            );

        // when
            List<GroupClassResponseDTO> result = groupClassService.createSchedule(request);

            // then
            verify(groupClassRepository).saveAll(groupClassListCaptor.capture());
            List<GroupClassEntity> saved = groupClassListCaptor.getValue();
            assertThat(saved).hasSize(2);
            assertThat(saved).allSatisfy(groupClass -> {
                assertThat(groupClass.isOneTime()).isFalse();
                assertThat(groupClass.getSubject()).isSameAs(subject);
                assertThat(groupClass.getRoom()).isSameAs(room);
                assertThat(groupClass.getGroups()).containsExactlyElementsOf(groups);
                assertThat(groupClass.getLecturers()).containsExactlyElementsOf(lecturers);
                assertThat(groupClass.getSlots()).hasSize(3);
                assertThat(groupClass.getSlots()).allSatisfy(slot -> {
                    assertThat(slot.getGroupClass()).isSameAs(groupClass);
                    assertThat(slot.getMsTeamsCode()).isNull();
                });
            });

            GroupClassEntity monday = findByStartTime(saved, LocalTime.of(8, 15));
            assertThat(slotDates(monday)).containsExactly(
                    LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 7));
            assertThat(monday.getEndTime()).isEqualTo(LocalTime.of(9, 45));

            GroupClassEntity thursday = findByStartTime(saved, LocalTime.of(13, 30));
            assertThat(slotDates(thursday)).containsExactly(
                    LocalDate.of(2026, 11, 26), LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 10));

            assertThat(result).hasSize(2);
        }

        @Test
        void shouldReturnClassesSortedByFirstDateThenStartTime() {
            // given
            stubReferenceData();
            stubSaveAllAndMapper();
            CreateScheduleRequestDTO request = new CreateScheduleRequestDTO(
                    LocalDate.of(2026, 11, 23),
                    LocalDate.of(2026, 11, 30),
                    Set.of(
                            scheduleEntry(DayOfWeek.WEDNESDAY, LocalTime.of(8, 0), LocalTime.of(9, 0)),
                            scheduleEntry(DayOfWeek.MONDAY, LocalTime.of(14, 0), LocalTime.of(15, 0)),
                            scheduleEntry(DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0))
                    )
            );

            // when
            List<GroupClassResponseDTO> result = groupClassService.createSchedule(request);

        // then
            assertThat(result)
                    .extracting(dto -> dto.slots().get(0).date(), GroupClassResponseDTO::startTime)
                    .containsExactly(
                            org.assertj.core.groups.Tuple.tuple("2026-11-23", "10:00"),
                            org.assertj.core.groups.Tuple.tuple("2026-11-23", "14:00"),
                            org.assertj.core.groups.Tuple.tuple("2026-11-25", "08:00")
                    );
        }

        @Test
        void shouldStartOnTheFirstMatchingWeekDayAfterTheStartDate() {
            // given
            stubReferenceData();
            stubSaveAllAndMapper();
            // Tuesday start: the first Monday is 2026-11-30
            CreateScheduleRequestDTO request = new CreateScheduleRequestDTO(
                    LocalDate.of(2026, 11, 24),
                    LocalDate.of(2026, 12, 8),
                    Set.of(scheduleEntry(DayOfWeek.MONDAY, START, END))
            );

            // when
            groupClassService.createSchedule(request);

            // then
            verify(groupClassRepository).saveAll(groupClassListCaptor.capture());
            assertThat(slotDates(groupClassListCaptor.getValue().get(0))).containsExactly(
                    LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 7));
    }

    @Test
        void shouldIncludeBothBoundaryDates() {
        // given
            stubReferenceData();
            stubSaveAllAndMapper();
            // Monday start and Monday end: both are included
            CreateScheduleRequestDTO request = new CreateScheduleRequestDTO(
                    LocalDate.of(2026, 11, 23),
                    LocalDate.of(2026, 11, 30),
                    Set.of(scheduleEntry(DayOfWeek.MONDAY, START, END))
            );

            // when
            groupClassService.createSchedule(request);

            // then
            verify(groupClassRepository).saveAll(groupClassListCaptor.capture());
            assertThat(slotDates(groupClassListCaptor.getValue().get(0))).containsExactly(
                    LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 30));
        }

        @Test
        void shouldAllowTheMaximumRangeOfFiveMonths() {
            // given
            stubReferenceData();
            stubSaveAllAndMapper();
            LocalDate start = LocalDate.of(2026, 11, 23);
            CreateScheduleRequestDTO request = new CreateScheduleRequestDTO(
                    start,
                    start.plusMonths(GroupClassService.MAX_SCHEDULE_RANGE_IN_MONTHS),
                    Set.of(scheduleEntry(DayOfWeek.MONDAY, START, END))
            );

        // when and then
            assertThat(groupClassService.createSchedule(request)).hasSize(1);
        }

        @Test
        void shouldLoadSharedReferenceDataOnlyOnce() {
            // given
            stubReferenceData();
            stubSaveAllAndMapper();
            CreateScheduleRequestDTO request = new CreateScheduleRequestDTO(
                    LocalDate.of(2026, 11, 23),
                    LocalDate.of(2026, 12, 13),
                    Set.of(
                            scheduleEntry(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(9, 0)),
                            scheduleEntry(DayOfWeek.TUESDAY, LocalTime.of(8, 0), LocalTime.of(9, 0)),
                            scheduleEntry(DayOfWeek.FRIDAY, LocalTime.of(8, 0), LocalTime.of(9, 0))
                    )
            );

            // when
            groupClassService.createSchedule(request);

            // then
            verify(subjectService, times(1)).getById(subjectId);
            verify(roomService, times(1)).getById(roomId);
            verify(academicGroupService, times(1)).getAllByIds(Set.of(groupId));
            verify(userService, times(1)).getLecturersByIds(Set.of(lecturerId));
    }

    @Test
        void shouldRejectEndDateBeforeStartDate() {
        // given
            CreateScheduleRequestDTO request = new CreateScheduleRequestDTO(
                    LocalDate.of(2026, 12, 1),
                    LocalDate.of(2026, 11, 1),
                    Set.of(scheduleEntry(DayOfWeek.MONDAY, START, END))
            );

            // when and then
            assertThatThrownBy(() -> groupClassService.createSchedule(request))
                    .isInstanceOf(InvalidScheduleException.class)
                    .hasMessage(ExceptionErrorConstants.SCHEDULE_END_DATE_BEFORE_START_DATE
                            .formatted(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 1)));

            verifyNothingLoadedOrSaved();
        }

        @Test
        void shouldRejectRangeLongerThanFiveMonths() {
            // given
            LocalDate start = LocalDate.of(2026, 11, 23);
            CreateScheduleRequestDTO request = new CreateScheduleRequestDTO(
                    start,
                    start.plusMonths(GroupClassService.MAX_SCHEDULE_RANGE_IN_MONTHS).plusDays(1),
                    Set.of(scheduleEntry(DayOfWeek.MONDAY, START, END))
            );

        // when and then
            assertThatThrownBy(() -> groupClassService.createSchedule(request))
                    .isInstanceOf(InvalidScheduleException.class)
                    .hasMessage(ExceptionErrorConstants.SCHEDULE_DATE_RANGE_TOO_LONG.formatted(
                            start,
                            start.plusMonths(GroupClassService.MAX_SCHEDULE_RANGE_IN_MONTHS).plusDays(1),
                            GroupClassService.MAX_SCHEDULE_RANGE_IN_MONTHS));

            verifyNothingLoadedOrSaved();
        }

        @Test
        void shouldRejectEntryWhoseEndTimeIsNotAfterStartTime() {
            // given
            CreateScheduleRequestDTO request = new CreateScheduleRequestDTO(
                    LocalDate.of(2026, 11, 23),
                    LocalDate.of(2026, 12, 13),
                    Set.of(scheduleEntry(DayOfWeek.MONDAY, END, START))
            );

            // when and then
            assertThatThrownBy(() -> groupClassService.createSchedule(request))
                    .isInstanceOf(InvalidScheduleException.class)
                    .hasMessage(ExceptionErrorConstants.SCHEDULE_SLOT_END_TIME_NOT_AFTER_START_TIME
                            .formatted(START, END));

            verifyNothingLoadedOrSaved();
        }

        @Test
        void shouldPropagateNotALecturerAndSaveNothing() {
            // given
            when(subjectService.getById(subjectId)).thenReturn(subject);
            when(roomService.getById(roomId)).thenReturn(room);
            when(academicGroupService.getAllByIds(Set.of(groupId))).thenReturn(groups);
            when(userService.getLecturersByIds(Set.of(lecturerId)))
                    .thenThrow(new NotALecturerException("not a lecturer"));
            CreateScheduleRequestDTO request = new CreateScheduleRequestDTO(
                    LocalDate.of(2026, 11, 23),
                    LocalDate.of(2026, 12, 13),
                    Set.of(scheduleEntry(DayOfWeek.MONDAY, START, END))
            );

            // when and then
            assertThatThrownBy(() -> groupClassService.createSchedule(request))
                    .isInstanceOf(NotALecturerException.class);

            verify(groupClassRepository, never()).saveAll(anyList());
        }

        private void verifyNothingLoadedOrSaved() {
            verifyNoInteractions(
                    subjectService, roomService, academicGroupService, userService, groupClassRepository
            );
        }

        private void stubSaveAllAndMapper() {
            when(groupClassRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
            when(groupClassMapper.toDto(any(GroupClassEntity.class)))
                    .thenAnswer(invocation -> responseDto(invocation.getArgument(0)));
        }
    }

    // ---------------------------------------------------------------- createGroupClass

    @Nested
    class CreateGroupClass {

        @Test
        void shouldCreateOneTimeClassWithSingleSlot() {
            // given
            stubReferenceData();
            when(groupClassRepository.save(any(GroupClassEntity.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));
            when(groupClassMapper.toDto(any(GroupClassEntity.class)))
                    .thenAnswer(invocation -> responseDto(invocation.getArgument(0)));
            CreateGroupClassRequestDTO request = createRequest(
                    true, List.of(new CreateClassSlotRequestDTO(LocalDate.of(2026, 12, 14), "teams-abc")));

            // when
            GroupClassResponseDTO result = groupClassService.createGroupClass(request);

            // then
            verify(groupClassRepository).save(groupClassCaptor.capture());
            GroupClassEntity saved = groupClassCaptor.getValue();
            assertThat(saved.isOneTime()).isTrue();
            assertThat(saved.getSubject()).isSameAs(subject);
            assertThat(saved.getRoom()).isSameAs(room);
            assertThat(saved.getGroups()).containsExactlyElementsOf(groups);
            assertThat(saved.getLecturers()).containsExactlyElementsOf(lecturers);
            assertThat(saved.getStartTime()).isEqualTo(START);
            assertThat(saved.getEndTime()).isEqualTo(END);
            assertThat(saved.getSlots()).hasSize(1);
            ClassSlotEntity slot = saved.getSlots().iterator().next();
            assertThat(slot.getClassDate()).isEqualTo(LocalDate.of(2026, 12, 14));
            assertThat(slot.getMsTeamsCode()).isEqualTo("teams-abc");
            assertThat(slot.getGroupClass()).isSameAs(saved);
            assertThat(result.oneTime()).isTrue();
            assertThat(result.slots()).containsExactly(new ClassSlotDTO(null, "2026-12-14", "teams-abc"));
        }

        @Test
        void shouldCreateRecurringClassWithManySlots() {
            // given
            stubReferenceData();
            when(groupClassRepository.save(any(GroupClassEntity.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));
            when(groupClassMapper.toDto(any(GroupClassEntity.class)))
                    .thenAnswer(invocation -> responseDto(invocation.getArgument(0)));
            CreateGroupClassRequestDTO request = createRequest(false, List.of(
                    new CreateClassSlotRequestDTO(LocalDate.of(2026, 12, 21), null),
                    new CreateClassSlotRequestDTO(LocalDate.of(2026, 12, 7), null),
                    new CreateClassSlotRequestDTO(LocalDate.of(2026, 12, 14), "t3")
            ));

            // when
            GroupClassResponseDTO result = groupClassService.createGroupClass(request);

            // then
            verify(groupClassRepository).save(groupClassCaptor.capture());
            assertThat(groupClassCaptor.getValue().isOneTime()).isFalse();
            assertThat(groupClassCaptor.getValue().getSlots()).hasSize(3);
            assertThat(result.oneTime()).isFalse();
            assertThat(result.slots()).extracting(ClassSlotDTO::date)
                    .containsExactly("2026-12-07", "2026-12-14", "2026-12-21");
        }

        @Test
        void shouldRejectOneTimeClassWithMoreThanOneSlot() {
            // given
            CreateGroupClassRequestDTO request = createRequest(true, List.of(
                    new CreateClassSlotRequestDTO(LocalDate.of(2026, 12, 14), null),
                    new CreateClassSlotRequestDTO(LocalDate.of(2026, 12, 21), null)
            ));

            // when and then
            assertThatThrownBy(() -> groupClassService.createGroupClass(request))
                    .isInstanceOf(InvalidScheduleException.class)
                    .hasMessage(ExceptionErrorConstants.ONE_TIME_CLASS_MULTIPLE_SLOTS.formatted(2));

            verifyNoInteractions(subjectService, roomService, academicGroupService, userService, groupClassRepository);
        }

        @Test
        void shouldRejectDuplicateSlotDates() {
            // given
            CreateGroupClassRequestDTO request = createRequest(false, List.of(
                    new CreateClassSlotRequestDTO(LocalDate.of(2026, 12, 14), null),
                    new CreateClassSlotRequestDTO(LocalDate.of(2026, 12, 14), "other")
            ));

            // when and then
            assertThatThrownBy(() -> groupClassService.createGroupClass(request))
                    .isInstanceOf(InvalidScheduleException.class)
                    .hasMessage(ExceptionErrorConstants.DUPLICATE_SLOT_DATES
                            .formatted(List.of(LocalDate.of(2026, 12, 14))));

            verifyNoInteractions(groupClassRepository);
        }

        @Test
        void shouldRejectEndTimeNotAfterStartTime() {
            // given
            CreateGroupClassRequestDTO request = new CreateGroupClassRequestDTO(
                    subjectId, roomId, Set.of(groupId), Set.of(lecturerId),
                    START, START, false,
                    List.of(new CreateClassSlotRequestDTO(LocalDate.of(2026, 12, 14), null))
            );

            // when and then
            assertThatThrownBy(() -> groupClassService.createGroupClass(request))
                    .isInstanceOf(InvalidScheduleException.class)
                    .hasMessage(ExceptionErrorConstants.SCHEDULE_SLOT_END_TIME_NOT_AFTER_START_TIME
                            .formatted(START, START));

            verifyNoInteractions(groupClassRepository);
        }

        @Test
        void shouldNotSaveWhenLecturerValidationFails() {
            // given
            when(subjectService.getById(subjectId)).thenReturn(subject);
            when(roomService.getById(roomId)).thenReturn(room);
            when(academicGroupService.getAllByIds(Set.of(groupId))).thenReturn(groups);
            when(userService.getLecturersByIds(Set.of(lecturerId)))
                    .thenThrow(new NotALecturerException("not a lecturer"));
            CreateGroupClassRequestDTO request = createRequest(
                    true, List.of(new CreateClassSlotRequestDTO(LocalDate.of(2026, 12, 14), null)));

            // when and then
            assertThatThrownBy(() -> groupClassService.createGroupClass(request))
                    .isInstanceOf(NotALecturerException.class);

            verify(groupClassRepository, never()).save(any());
        }

        @Test
        void shouldPropagateUnknownSubject() {
            // given
            when(subjectService.getById(subjectId))
                    .thenThrow(new ResourceNotFoundException(
                            ExceptionErrorConstants.SUBJECT_NOT_FOUND.formatted(subjectId)));
            CreateGroupClassRequestDTO request = createRequest(
                    true, List.of(new CreateClassSlotRequestDTO(LocalDate.of(2026, 12, 14), null)));

            // when and then
            assertThatThrownBy(() -> groupClassService.createGroupClass(request))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage(ExceptionErrorConstants.SUBJECT_NOT_FOUND.formatted(subjectId));

            verify(groupClassRepository, never()).save(any());
        }
    }

    // ---------------------------------------------------------------- updateGroupClass

    @Nested
    class UpdateGroupClass {

        @Test
        void shouldReplaceDetailsAndKeepSlotsAndType() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClass(classId, false, LocalDate.of(2026, 12, 7));
            ClassSlotEntity existingSlot = existing.getSlots().iterator().next();
            existingSlot.setMsTeamsCode("keep-me");
            SubjectEntity newSubject = new SubjectEntity();
            RoomEntity newRoom = new RoomEntity();
            Set<AcademicGroupEntity> newGroups = Set.of(new AcademicGroupEntity(), new AcademicGroupEntity());
            Set<UserEntity> newLecturers = Set.of(new UserEntity());
            UUID newSubjectId = UUID.randomUUID();
            UUID newRoomId = UUID.randomUUID();
            UUID newGroupId = UUID.randomUUID();
            UUID newLecturerId = UUID.randomUUID();

            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            when(subjectService.getById(newSubjectId)).thenReturn(newSubject);
            when(roomService.getById(newRoomId)).thenReturn(newRoom);
            when(academicGroupService.getAllByIds(Set.of(newGroupId))).thenReturn(newGroups);
            when(userService.getLecturersByIds(Set.of(newLecturerId))).thenReturn(newLecturers);
            when(groupClassMapper.toDto(existing)).thenAnswer(invocation -> responseDto(existing));

            // when
            GroupClassResponseDTO result = groupClassService.updateGroupClass(
                    classId,
                    new UpdateGroupClassRequestDTO(
                            newSubjectId, newRoomId, Set.of(newGroupId), Set.of(newLecturerId),
                            LocalTime.of(10, 0), LocalTime.of(11, 30), null, null
                    )
            );

            // then
            assertThat(existing.getSubject()).isSameAs(newSubject);
            assertThat(existing.getRoom()).isSameAs(newRoom);
            assertThat(existing.getGroups()).isEqualTo(newGroups);
            assertThat(existing.getLecturers()).isEqualTo(newLecturers);
            assertThat(existing.getStartTime()).isEqualTo(LocalTime.of(10, 0));
            assertThat(existing.getEndTime()).isEqualTo(LocalTime.of(11, 30));
            assertThat(existing.isOneTime()).isFalse();
            assertThat(existing.getSlots()).containsExactly(existingSlot);
            assertThat(existingSlot.getMsTeamsCode()).isEqualTo("keep-me");
            assertThat(result.startTime()).isEqualTo("10:00");
        }

        @Test
        void shouldThrowWhenClassDoesNotExist() {
            // given
            UUID classId = UUID.randomUUID();
            when(groupClassRepository.findById(classId)).thenReturn(Optional.empty());

            // when and then
            assertThatThrownBy(() -> groupClassService.updateGroupClass(classId, updateRequest(START, END)))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage(ExceptionErrorConstants.GROUP_CLASS_NOT_FOUND.formatted(classId));

            verifyNoInteractions(subjectService, roomService, academicGroupService, userService);
        }

        @Test
        void shouldRejectEndTimeNotAfterStartTimeAndLeaveClassUnchanged() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClass(classId, false, LocalDate.of(2026, 12, 7));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));

            // when and then
            assertThatThrownBy(() -> groupClassService.updateGroupClass(classId, updateRequest(END, START)))
                    .isInstanceOf(InvalidScheduleException.class)
                    .hasMessage(ExceptionErrorConstants.SCHEDULE_SLOT_END_TIME_NOT_AFTER_START_TIME
                            .formatted(START, END));

            assertThat(existing.getStartTime()).isEqualTo(START);
            assertThat(existing.getEndTime()).isEqualTo(END);
            verifyNoInteractions(subjectService, roomService, academicGroupService, userService);
        }

        @Test
        void shouldPropagateNotALecturer() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClass(classId, false, LocalDate.of(2026, 12, 7));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            when(subjectService.getById(subjectId)).thenReturn(subject);
            when(roomService.getById(roomId)).thenReturn(room);
            when(academicGroupService.getAllByIds(Set.of(groupId))).thenReturn(groups);
            when(userService.getLecturersByIds(Set.of(lecturerId)))
                    .thenThrow(new NotALecturerException("not a lecturer"));

            // when and then
            assertThatThrownBy(() -> groupClassService.updateGroupClass(classId, updateRequest(START, END)))
                    .isInstanceOf(NotALecturerException.class);
        }

        // ------------------------------------------------------------ dateFrom and slot

        @BeforeEach
        void identifyReferences() {
            identifyReferenceData();
        }

        @Test
        void shouldRejectDateFromAndSlotProvidedTogether() {
            // given
            UpdateGroupClassRequestDTO request = updateRequest(
                    subjectId, LocalDate.of(2026, 12, 14),
                    new ClassSlotDTO(UUID.randomUUID(), "2026-12-14", null));

            // when and then
            assertThatThrownBy(() -> groupClassService.updateGroupClass(UUID.randomUUID(), request))
                    .isInstanceOf(InvalidScheduleException.class)
                    .hasMessage(ExceptionErrorConstants.UPDATE_DATE_FROM_AND_SLOT_TOGETHER);

            verifyNoInteractions(groupClassRepository, subjectService, roomService, academicGroupService, userService);
        }

        @Test
        void shouldMoveSlotsFromDateToNewRecurringClassAndKeepEarlierOnesInOldClass() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClassWithSlotIds(classId, false,
                    LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 21));
            slotOn(existing, LocalDate.of(2026, 12, 14)).setMsTeamsCode("teams-2");
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            stubReferenceData();
            when(groupClassRepository.save(any(GroupClassEntity.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));
            when(groupClassMapper.toDto(any(GroupClassEntity.class)))
                    .thenAnswer(invocation -> responseDto(invocation.getArgument(0)));

            // when
            GroupClassResponseDTO result = groupClassService.updateGroupClass(
                    classId, updateRequest(subjectId, LocalDate.of(2026, 12, 14), null));

            // then
            verify(groupClassRepository).save(groupClassCaptor.capture());
            GroupClassEntity created = groupClassCaptor.getValue();
            assertThat(created).isNotSameAs(existing);
            assertThat(created.isOneTime()).isFalse();
            assertThat(created.getSubject()).isSameAs(subject);
            assertThat(slotDates(created)).containsExactly(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 21));
            assertThat(slotOn(created, LocalDate.of(2026, 12, 14)).getMsTeamsCode()).isEqualTo("teams-2");
            assertThat(created.getSlots()).allSatisfy(slot -> assertThat(slot.getGroupClass()).isSameAs(created));
            assertThat(slotDates(existing)).containsExactly(LocalDate.of(2026, 12, 7));
            verify(groupClassRepository, never()).delete(any(GroupClassEntity.class));
            assertThat(result.oneTime()).isFalse();
            assertThat(result.slots()).extracting(ClassSlotDTO::date).containsExactly("2026-12-14", "2026-12-21");
        }

        @Test
        void shouldDeleteOldClass_whenAllItsSlotsAreMovedFromDate() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClassWithSlotIds(classId, false,
                    LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            stubReferenceData();
            when(groupClassRepository.save(any(GroupClassEntity.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));
            when(groupClassMapper.toDto(any(GroupClassEntity.class)))
                    .thenAnswer(invocation -> responseDto(invocation.getArgument(0)));

            // when
            GroupClassResponseDTO result = groupClassService.updateGroupClass(
                    classId, updateRequest(subjectId, LocalDate.of(2026, 12, 7), null));

            // then
            assertThat(existing.getSlots()).isEmpty();
            verify(groupClassRepository).delete(existing);
            assertThat(result.slots()).extracting(ClassSlotDTO::date).containsExactly("2026-12-07", "2026-12-14");
        }

        @Test
        void shouldThrowNotFound_whenNoSlotsOnOrAfterDateFrom() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClassWithSlotIds(classId, false, LocalDate.of(2026, 12, 7));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            stubReferenceData();

            // when and then
            assertThatThrownBy(() -> groupClassService.updateGroupClass(
                    classId, updateRequest(subjectId, LocalDate.of(2027, 1, 1), null)))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage(ExceptionErrorConstants.NO_SLOTS_FROM_DATE.formatted(classId, LocalDate.of(2027, 1, 1)));

            verify(groupClassRepository, never()).save(any(GroupClassEntity.class));
            assertThat(existing.getSlots()).hasSize(1);
        }

        @Test
        void shouldUpdateSlotInPlace_whenClassDataIsTheSame() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClassWithSlotIds(classId, false,
                    LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
            ClassSlotEntity slot = slotOn(existing, LocalDate.of(2026, 12, 7));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            stubReferenceData();
            when(classSlotRepository.existsByGroupClassIdAndClassDate(classId, LocalDate.of(2026, 12, 9)))
                    .thenReturn(false);
            when(groupClassMapper.toDto(existing)).thenAnswer(invocation -> responseDto(existing));

            // when
            GroupClassResponseDTO result = groupClassService.updateGroupClass(classId, updateRequest(
                    subjectId, null, new ClassSlotDTO(slot.getId(), "2026-12-09", "teams-new")));

            // then
            assertThat(slot.getClassDate()).isEqualTo(LocalDate.of(2026, 12, 9));
            assertThat(slot.getMsTeamsCode()).isEqualTo("teams-new");
            assertThat(existing.isOneTime()).isFalse();
            verify(groupClassRepository, never()).save(any(GroupClassEntity.class));
            verify(groupClassRepository, never()).delete(any(GroupClassEntity.class));
            assertThat(result.id()).isEqualTo(classId);
            assertThat(result.slots()).extracting(ClassSlotDTO::date).containsExactly("2026-12-09", "2026-12-14");
        }

        @Test
        void shouldNotCheckForConflicts_whenSlotDateStaysTheSame() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClassWithSlotIds(classId, false, LocalDate.of(2026, 12, 7));
            ClassSlotEntity slot = slotOn(existing, LocalDate.of(2026, 12, 7));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            stubReferenceData();
            when(groupClassMapper.toDto(existing)).thenAnswer(invocation -> responseDto(existing));

            // when
            groupClassService.updateGroupClass(classId, updateRequest(
                    subjectId, null, new ClassSlotDTO(slot.getId(), "2026-12-07", "teams-only")));

            // then
            verify(classSlotRepository, never()).existsByGroupClassIdAndClassDate(any(), any());
            assertThat(slot.getMsTeamsCode()).isEqualTo("teams-only");
        }

        @Test
        void shouldCreateOneTimeClassWithMovedSlot_whenDataDiffersOnRecurringClass() {
            // given
            UUID classId = UUID.randomUUID();
            UUID otherSubjectId = UUID.randomUUID();
            GroupClassEntity existing = existingClassWithSlotIds(classId, false,
                    LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
            ClassSlotEntity slot = slotOn(existing, LocalDate.of(2026, 12, 7));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            SubjectEntity otherSubject = stubOtherSubject(otherSubjectId);
            when(groupClassRepository.save(any(GroupClassEntity.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));
            when(groupClassMapper.toDto(any(GroupClassEntity.class)))
                    .thenAnswer(invocation -> responseDto(invocation.getArgument(0)));

            // when
            GroupClassResponseDTO result = groupClassService.updateGroupClass(classId, updateRequest(
                    otherSubjectId, null, new ClassSlotDTO(slot.getId(), "2026-12-09", "teams-new")));

            // then
            verify(groupClassRepository).save(groupClassCaptor.capture());
            GroupClassEntity created = groupClassCaptor.getValue();
            assertThat(created.isOneTime()).isTrue();
            assertThat(created.getSubject()).isSameAs(otherSubject);
            assertThat(created.getSlots()).hasSize(1);
            assertThat(slotOn(created, LocalDate.of(2026, 12, 9)).getMsTeamsCode()).isEqualTo("teams-new");
            assertThat(existing.getSubject()).isSameAs(subject);
            assertThat(slotDates(existing)).containsExactly(LocalDate.of(2026, 12, 14));
            verify(groupClassRepository, never()).delete(any(GroupClassEntity.class));
            assertThat(result.oneTime()).isTrue();
            assertThat(result.slots()).extracting(ClassSlotDTO::date).containsExactly("2026-12-09");
        }

        @Test
        void shouldDeleteOldClass_whenItsOnlySlotMovesToNewOneTimeClass() {
            // given
            UUID classId = UUID.randomUUID();
            UUID otherSubjectId = UUID.randomUUID();
            GroupClassEntity existing = existingClassWithSlotIds(classId, false, LocalDate.of(2026, 12, 7));
            ClassSlotEntity slot = slotOn(existing, LocalDate.of(2026, 12, 7));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            stubOtherSubject(otherSubjectId);
            when(groupClassRepository.save(any(GroupClassEntity.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));
            when(groupClassMapper.toDto(any(GroupClassEntity.class)))
                    .thenAnswer(invocation -> responseDto(invocation.getArgument(0)));

            // when
            groupClassService.updateGroupClass(classId, updateRequest(
                    otherSubjectId, null, new ClassSlotDTO(slot.getId(), "2026-12-07", null)));

            // then
            assertThat(existing.getSlots()).isEmpty();
            verify(groupClassRepository).delete(existing);
        }

        @Test
        void shouldEditOneTimeClassInPlace_whenDataDiffers() {
            // given
            UUID classId = UUID.randomUUID();
            UUID otherSubjectId = UUID.randomUUID();
            GroupClassEntity existing = existingClassWithSlotIds(classId, true, LocalDate.of(2026, 12, 7));
            ClassSlotEntity slot = slotOn(existing, LocalDate.of(2026, 12, 7));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            SubjectEntity otherSubject = stubOtherSubject(otherSubjectId);
            when(classSlotRepository.existsByGroupClassIdAndClassDate(classId, LocalDate.of(2026, 12, 8)))
                    .thenReturn(false);
            when(groupClassMapper.toDto(existing)).thenAnswer(invocation -> responseDto(existing));

            // when
            GroupClassResponseDTO result = groupClassService.updateGroupClass(classId, updateRequest(
                    otherSubjectId, null, new ClassSlotDTO(slot.getId(), "2026-12-08", "teams-new")));

            // then
            assertThat(existing.getSubject()).isSameAs(otherSubject);
            assertThat(existing.isOneTime()).isTrue();
            assertThat(slot.getClassDate()).isEqualTo(LocalDate.of(2026, 12, 8));
            assertThat(slot.getMsTeamsCode()).isEqualTo("teams-new");
            verify(groupClassRepository, never()).save(any(GroupClassEntity.class));
            verify(groupClassRepository, never()).delete(any(GroupClassEntity.class));
            assertThat(result.id()).isEqualTo(classId);
        }

        @Test
        void shouldThrowNotFound_whenSlotIdDoesNotBelongToClass() {
            // given
            UUID classId = UUID.randomUUID();
            UUID unknownSlotId = UUID.randomUUID();
            GroupClassEntity existing = existingClassWithSlotIds(classId, false, LocalDate.of(2026, 12, 7));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            stubReferenceData();

            // when and then
            assertThatThrownBy(() -> groupClassService.updateGroupClass(classId, updateRequest(
                    subjectId, null, new ClassSlotDTO(unknownSlotId, "2026-12-09", null))))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage(ExceptionErrorConstants.CLASS_SLOT_ID_NOT_FOUND.formatted(classId, unknownSlotId));
        }

        @Test
        void shouldThrowConflict_whenSlotIsMovedToTakenDate() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClassWithSlotIds(classId, false,
                    LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
            ClassSlotEntity slot = slotOn(existing, LocalDate.of(2026, 12, 7));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            stubReferenceData();
            when(classSlotRepository.existsByGroupClassIdAndClassDate(classId, LocalDate.of(2026, 12, 14)))
                    .thenReturn(true);

            // when and then
            assertThatThrownBy(() -> groupClassService.updateGroupClass(classId, updateRequest(
                    subjectId, null, new ClassSlotDTO(slot.getId(), "2026-12-14", null))))
                    .isInstanceOf(ClassSlotConflictException.class)
                    .hasMessage(ExceptionErrorConstants.CLASS_SLOT_ALREADY_EXISTS
                            .formatted(classId, LocalDate.of(2026, 12, 14)));

            assertThat(slot.getClassDate()).isEqualTo(LocalDate.of(2026, 12, 7));
        }

        @Test
        void shouldThrowInvalidSchedule_whenSlotDateIsNotARealDate() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClassWithSlotIds(classId, false, LocalDate.of(2026, 12, 7));
            ClassSlotEntity slot = slotOn(existing, LocalDate.of(2026, 12, 7));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            stubReferenceData();

            // when and then
            assertThatThrownBy(() -> groupClassService.updateGroupClass(classId, updateRequest(
                    subjectId, null, new ClassSlotDTO(slot.getId(), "2026-02-31", null))))
                    .isInstanceOf(InvalidScheduleException.class)
                    .hasMessage(ExceptionErrorConstants.INVALID_SLOT_DATE.formatted("2026-02-31"));
        }
    }

    // ---------------------------------------------------------------- deleteGroupClass

    @Nested
    class DeleteGroupClass {

        @Test
        void shouldDeleteExistingClass() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClass(classId, false, LocalDate.of(2026, 12, 7));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));

            // when
            groupClassService.deleteGroupClass(classId);

            // then
            verify(groupClassRepository).delete(existing);
        }

        @Test
        void shouldThrowWhenClassDoesNotExist() {
            // given
            UUID classId = UUID.randomUUID();
            when(groupClassRepository.findById(classId)).thenReturn(Optional.empty());

            // when and then
            assertThatThrownBy(() -> groupClassService.deleteGroupClass(classId))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage(ExceptionErrorConstants.GROUP_CLASS_NOT_FOUND.formatted(classId));

            verify(groupClassRepository, never()).delete(any());
        }
    }

    // ---------------------------------------------------------------- createClassSlot

    @Nested
    class CreateClassSlot {

        @Test
        void shouldAddSlotToRecurringClassWithoutCheckingTheOneTimeRule() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClass(classId, false, LocalDate.of(2026, 12, 7));
            LocalDate newDate = LocalDate.of(2026, 12, 24);
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            when(classSlotRepository.existsByGroupClassIdAndClassDate(classId, newDate)).thenReturn(false);
            when(groupClassMapper.toDto(existing)).thenAnswer(invocation -> responseDto(existing));

            // when
            GroupClassResponseDTO result = groupClassService.createClassSlot(
                    classId, new CreateClassSlotRequestDTO(newDate, "teams-x"));

            // then
            verify(classSlotRepository, never()).existsByGroupClassId(any());
            verify(classSlotRepository).save(slotCaptor.capture());
            ClassSlotEntity saved = slotCaptor.getValue();
            assertThat(saved.getClassDate()).isEqualTo(newDate);
            assertThat(saved.getMsTeamsCode()).isEqualTo("teams-x");
            assertThat(saved.getGroupClass()).isSameAs(existing);
            assertThat(existing.getSlots()).contains(saved).hasSize(2);
            assertThat(result.slots()).extracting(ClassSlotDTO::date).containsExactly("2026-12-07", "2026-12-24");
        }

        @Test
        void shouldAddSlotToOneTimeClassThatHasNoSlotYet() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClass(classId, true);
            LocalDate newDate = LocalDate.of(2026, 12, 24);
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            when(classSlotRepository.existsByGroupClassId(classId)).thenReturn(false);
            when(classSlotRepository.existsByGroupClassIdAndClassDate(classId, newDate)).thenReturn(false);
            when(groupClassMapper.toDto(existing)).thenAnswer(invocation -> responseDto(existing));

            // when
            groupClassService.createClassSlot(classId, new CreateClassSlotRequestDTO(newDate, null));

            // then
            verify(classSlotRepository).save(any(ClassSlotEntity.class));
            assertThat(existing.getSlots()).hasSize(1);
        }

        @Test
        void shouldRejectSecondSlotForOneTimeClass() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClass(classId, true, LocalDate.of(2026, 12, 7));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            when(classSlotRepository.existsByGroupClassId(classId)).thenReturn(true);

            // when and then
            assertThatThrownBy(() -> groupClassService.createClassSlot(
                    classId, new CreateClassSlotRequestDTO(LocalDate.of(2026, 12, 24), null)))
                    .isInstanceOf(ClassSlotConflictException.class)
                    .hasMessage(ExceptionErrorConstants.ONE_TIME_CLASS_ALREADY_HAS_SLOT.formatted(classId));

            verify(classSlotRepository, never()).save(any());
            assertThat(existing.getSlots()).hasSize(1);
        }

        @Test
        void shouldRejectDuplicateDate() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClass(classId, false, LocalDate.of(2026, 12, 7));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            when(classSlotRepository.existsByGroupClassIdAndClassDate(classId, LocalDate.of(2026, 12, 7)))
                    .thenReturn(true);

            // when and then
            assertThatThrownBy(() -> groupClassService.createClassSlot(
                    classId, new CreateClassSlotRequestDTO(LocalDate.of(2026, 12, 7), null)))
                    .isInstanceOf(ClassSlotConflictException.class)
                    .hasMessage(ExceptionErrorConstants.CLASS_SLOT_ALREADY_EXISTS
                            .formatted(classId, LocalDate.of(2026, 12, 7)));

            verify(classSlotRepository, never()).save(any());
        }

        @Test
        void shouldThrowWhenClassDoesNotExist() {
            // given
            UUID classId = UUID.randomUUID();
            when(groupClassRepository.findById(classId)).thenReturn(Optional.empty());

            // when and then
            assertThatThrownBy(() -> groupClassService.createClassSlot(
                    classId, new CreateClassSlotRequestDTO(LocalDate.of(2026, 12, 7), null)))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage(ExceptionErrorConstants.GROUP_CLASS_NOT_FOUND.formatted(classId));

            verifyNoInteractions(classSlotRepository);
        }
    }

    // ---------------------------------------------------------------- deleteClassSlot

    @Nested
    class DeleteClassSlot {

        @Test
        void shouldRemoveOnlyTheSlotWithTheGivenIdAndReturnTheClass() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClassWithSlotIds(classId, false,
                    LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 21));
            ClassSlotEntity slot = slotOn(existing, LocalDate.of(2026, 12, 14));
            when(classSlotRepository.findById(slot.getId())).thenReturn(Optional.of(slot));
            when(groupClassMapper.toDto(existing)).thenAnswer(invocation -> responseDto(existing));

            // when
            Optional<GroupClassResponseDTO> result = groupClassService.deleteClassSlot(slot.getId());

            // then
            assertThat(slotDates(existing)).containsExactly(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 21));
            assertThat(result).isPresent();
            assertThat(result.get().id()).isEqualTo(classId);
            assertThat(result.get().slots()).extracting(ClassSlotDTO::date).containsExactly("2026-12-07", "2026-12-21");
            verify(groupClassRepository, never()).delete(any(GroupClassEntity.class));
        }

        @Test
        void shouldDeleteTheClassAndReturnNothing_whenTheLastSlotIsRemoved() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClassWithSlotIds(classId, false, LocalDate.of(2026, 12, 7));
            ClassSlotEntity slot = slotOn(existing, LocalDate.of(2026, 12, 7));
            when(classSlotRepository.findById(slot.getId())).thenReturn(Optional.of(slot));

            // when
            Optional<GroupClassResponseDTO> result = groupClassService.deleteClassSlot(slot.getId());

            // then
            assertThat(result).isEmpty();
            assertThat(existing.getSlots()).isEmpty();
            verify(groupClassRepository).delete(existing);
            verifyNoInteractions(groupClassMapper);
        }

        @Test
        void shouldThrowWhenSlotDoesNotExist() {
            // given
            UUID slotId = UUID.randomUUID();
            when(classSlotRepository.findById(slotId)).thenReturn(Optional.empty());

            // when and then
            assertThatThrownBy(() -> groupClassService.deleteClassSlot(slotId))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage(ExceptionErrorConstants.SLOT_NOT_FOUND.formatted(slotId));

            verify(groupClassRepository, never()).delete(any(GroupClassEntity.class));
        }
    }

    // ---------------------------------------------------------------- deleteClassSlotsFromDate

    @Nested
    class DeleteClassSlotsFromDate {

        @Test
        void shouldRemoveSlotsOnOrAfterTheDateAndKeepEarlierOnes() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClassWithSlotIds(classId, false,
                    LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 21));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            when(groupClassMapper.toDto(existing)).thenAnswer(invocation -> responseDto(existing));

            // when
            Optional<GroupClassResponseDTO> result = groupClassService.deleteClassSlotsFromDate(
                    classId, LocalDate.of(2026, 12, 14));

            // then
            assertThat(slotDates(existing)).containsExactly(LocalDate.of(2026, 12, 7));
            assertThat(result).isPresent();
            assertThat(result.get().id()).isEqualTo(classId);
            assertThat(result.get().slots()).extracting(ClassSlotDTO::date).containsExactly("2026-12-07");
            verify(groupClassRepository, never()).delete(any(GroupClassEntity.class));
        }

        @Test
        void shouldTreatTheDateAsInclusive() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClassWithSlotIds(classId, false,
                    LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));
            when(groupClassMapper.toDto(existing)).thenAnswer(invocation -> responseDto(existing));

            // when
            groupClassService.deleteClassSlotsFromDate(classId, LocalDate.of(2026, 12, 14));

            // then
            assertThat(slotDates(existing)).containsExactly(LocalDate.of(2026, 12, 7));
        }

        @Test
        void shouldDeleteTheClassAndReturnNothing_whenAllSlotsAreRemoved() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClassWithSlotIds(classId, false,
                    LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));

            // when
            Optional<GroupClassResponseDTO> result = groupClassService.deleteClassSlotsFromDate(
                    classId, LocalDate.of(2026, 12, 7));

            // then
            assertThat(result).isEmpty();
            assertThat(existing.getSlots()).isEmpty();
            verify(groupClassRepository).delete(existing);
            verifyNoInteractions(groupClassMapper);
        }

        @Test
        void shouldThrowNotFound_whenNoSlotsAreOnOrAfterTheDate() {
            // given
            UUID classId = UUID.randomUUID();
            GroupClassEntity existing = existingClassWithSlotIds(classId, false, LocalDate.of(2026, 12, 7));
            when(groupClassRepository.findById(classId)).thenReturn(Optional.of(existing));

            // when and then
            assertThatThrownBy(() -> groupClassService.deleteClassSlotsFromDate(classId, LocalDate.of(2027, 1, 1)))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage(ExceptionErrorConstants.NO_SLOTS_FROM_DATE.formatted(classId, LocalDate.of(2027, 1, 1)));

            assertThat(existing.getSlots()).hasSize(1);
            verify(groupClassRepository, never()).delete(any(GroupClassEntity.class));
        }

        @Test
        void shouldThrowNotFound_whenClassDoesNotExist() {
            // given
            UUID classId = UUID.randomUUID();
            when(groupClassRepository.findById(classId)).thenReturn(Optional.empty());

            // when and then
            assertThatThrownBy(() -> groupClassService.deleteClassSlotsFromDate(classId, LocalDate.of(2026, 12, 7)))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage(ExceptionErrorConstants.GROUP_CLASS_NOT_FOUND.formatted(classId));
        }
    }

    // ---------------------------------------------------------------- helpers

    private void stubReferenceData() {
        when(subjectService.getById(subjectId)).thenReturn(subject);
        when(roomService.getById(roomId)).thenReturn(room);
        when(academicGroupService.getAllByIds(Set.of(groupId))).thenReturn(groups);
        when(userService.getLecturersByIds(Set.of(lecturerId))).thenReturn(lecturers);
    }

    private ScheduleGroupClassDTO scheduleEntry(DayOfWeek weekDay, LocalTime start, LocalTime end) {
        return new ScheduleGroupClassDTO(subjectId, roomId, Set.of(groupId), Set.of(lecturerId), weekDay, start, end);
    }

    private CreateGroupClassRequestDTO createRequest(boolean oneTime, List<CreateClassSlotRequestDTO> slots) {
        return new CreateGroupClassRequestDTO(
                subjectId, roomId, Set.of(groupId), Set.of(lecturerId), START, END, oneTime, slots);
    }

    private UpdateGroupClassRequestDTO updateRequest(LocalTime start, LocalTime end) {
        return new UpdateGroupClassRequestDTO(
                subjectId, roomId, Set.of(groupId), Set.of(lecturerId), start, end, null, null);
    }

    private UpdateGroupClassRequestDTO updateRequest(UUID requestedSubjectId, LocalDate dateFrom, ClassSlotDTO slot) {
        return new UpdateGroupClassRequestDTO(
                requestedSubjectId, roomId, Set.of(groupId), Set.of(lecturerId), START, END, dateFrom, slot);
    }

    /**
     * Gives the shared reference entities the ids used by the requests, so that "same data" can be detected.
     */
    private void identifyReferenceData() {
        subject.setId(subjectId);
        room.setId(roomId);
        groups.iterator().next().setId(groupId);
        lecturers.iterator().next().setId(lecturerId);
    }

    private SubjectEntity stubOtherSubject(UUID otherSubjectId) {
        SubjectEntity otherSubject = new SubjectEntity();
        otherSubject.setId(otherSubjectId);
        when(subjectService.getById(otherSubjectId)).thenReturn(otherSubject);
        when(roomService.getById(roomId)).thenReturn(room);
        when(academicGroupService.getAllByIds(Set.of(groupId))).thenReturn(groups);
        when(userService.getLecturersByIds(Set.of(lecturerId))).thenReturn(lecturers);
        return otherSubject;
    }

    private GroupClassEntity existingClassWithSlotIds(UUID id, boolean oneTime, LocalDate... dates) {
        GroupClassEntity groupClass = existingClass(id, oneTime, dates);
        groupClass.getSlots().forEach(slot -> slot.setId(UUID.randomUUID()));
        return groupClass;
    }

    private ClassSlotEntity slotOn(GroupClassEntity groupClass, LocalDate date) {
        return groupClass.getSlots().stream()
                .filter(slot -> slot.getClassDate().equals(date))
                .findFirst()
                .orElseThrow();
    }

    /**
     * Stand-in for the real mapper: the class fields and its slots sorted by date.
     */
    private GroupClassResponseDTO responseDto(GroupClassEntity groupClass) {
        return new GroupClassResponseDTO(
                groupClass.getId(), 0, 0, "Subject", "SUB", "lecture", groupClass.isOneTime(),
                Set.of(), Set.of(), "Building", "Room",
                groupClass.getStartTime().toString(),
                groupClass.getEndTime().toString(),
                90,
                groupClass.getSlots().stream()
                        .sorted(Comparator.comparing(ClassSlotEntity::getClassDate))
                        .map(slot -> new ClassSlotDTO(
                                slot.getId(), slot.getClassDate().toString(), slot.getMsTeamsCode()))
                        .toList()
        );
    }
    private GroupClassEntity existingClass(UUID id, boolean oneTime, LocalDate... dates) {
        GroupClassEntity groupClass = new GroupClassEntity();
        groupClass.setId(id);
        groupClass.setOneTime(oneTime);
        groupClass.setStartTime(START);
        groupClass.setEndTime(END);
        groupClass.setSubject(subject);
        groupClass.setRoom(room);
        groupClass.setGroups(new HashSet<>(groups));
        groupClass.setLecturers(new HashSet<>(lecturers));
        for (LocalDate date : dates) {
            ClassSlotEntity slot = new ClassSlotEntity();
            slot.setGroupClass(groupClass);
            slot.setClassDate(date);
            groupClass.getSlots().add(slot);
        }
        return groupClass;
    }

    private List<LocalDate> slotDates(GroupClassEntity groupClass) {
        return groupClass.getSlots().stream()
                .map(ClassSlotEntity::getClassDate)
                .sorted()
                .toList();
    }

    private GroupClassEntity findByStartTime(List<GroupClassEntity> classes, LocalTime startTime) {
        return classes.stream()
                .filter(groupClass -> groupClass.getStartTime().equals(startTime))
                .findFirst()
                .orElseThrow();
    }

    /**
     * Stand-in for the real mapper: earliest slot date as classDate and sorted slots.
     */
    private GroupClassEntryResponseDTO entryDto() {
        return new GroupClassEntryResponseDTO(
                UUID.randomUUID(), UUID.randomUUID(), "08:15", "09:45", "English B22", "ENG",
                "language course", false, "Aula A", "Main Campus", Set.of("Kowalski Jan")
        );
    }
}
