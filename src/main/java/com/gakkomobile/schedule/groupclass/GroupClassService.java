package com.gakkomobile.schedule.groupclass;

import com.gakkomobile.schedule.academicgroup.AcademicGroupEntity;
import com.gakkomobile.schedule.academicgroup.AcademicGroupService;
import com.gakkomobile.schedule.building.BuildingService;
import com.gakkomobile.common.exception.ExceptionErrorConstants;
import com.gakkomobile.common.exception.ResourceNotFoundException;
import com.gakkomobile.schedule.groupclass.dto.ClassSlotDTO;
import com.gakkomobile.schedule.groupclass.dto.CreateClassSlotRequestDTO;
import com.gakkomobile.schedule.groupclass.dto.CreateGroupClassRequestDTO;
import com.gakkomobile.schedule.groupclass.dto.CreateScheduleRequestDTO;
import com.gakkomobile.schedule.groupclass.dto.GroupClassEntryResponseDTO;
import com.gakkomobile.schedule.groupclass.dto.GroupClassResponseDTO;
import com.gakkomobile.schedule.groupclass.dto.UpdateGroupClassRequestDTO;
import com.gakkomobile.schedule.groupclass.dto.ScheduleGroupClassDTO;
import com.gakkomobile.schedule.groupclass.exception.ClassSlotConflictException;
import com.gakkomobile.schedule.groupclass.exception.InvalidScheduleException;
import com.gakkomobile.schedule.room.RoomEntity;
import com.gakkomobile.schedule.room.RoomService;
import com.gakkomobile.schedule.semester.SemesterService;
import com.gakkomobile.schedule.studies.StudiesService;
import com.gakkomobile.schedule.subject.SubjectEntity;
import com.gakkomobile.schedule.subject.SubjectService;
import com.gakkomobile.security.user.UserEntity;
import com.gakkomobile.security.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GroupClassService {

    private final GroupClassRepository groupClassRepository;
    private final ClassSlotRepository classSlotRepository;
    private final AcademicGroupService academicGroupService;
    private final GroupClassMapper groupClassMapper;
    private final SubjectService subjectService;
    private final RoomService roomService;
    private final UserService userService;
    private final BuildingService buildingService;
    private final StudiesService studiesService;
    private final SemesterService semesterService;

    static final int MAX_SCHEDULE_RANGE_IN_MONTHS = 5;
    private static final Sort SEARCH_SORT = Sort.by("classDate", "groupClass.startTime", "id");

    @Transactional(readOnly = true)
    public Page<GroupClassEntryResponseDTO> searchGroupClasses(
            GroupClassSearchCriteria criteria,
            Pageable pageable
    ) {
        validateSearchCriteria(criteria);

        Pageable sortedPageable = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                SEARCH_SORT
        );

        return classSlotRepository
                .findAll(ClassSlotSpecifications.matching(criteria), sortedPageable)
                .map(groupClassMapper::toEntryDto);
    }

    @Transactional(readOnly = true)
    public GroupClassResponseDTO getGroupClass(UUID id) {
        return groupClassMapper.toDto(getGroupClassOrThrow(id));
    }

    @Transactional
    public List<GroupClassResponseDTO> createSchedule(CreateScheduleRequestDTO request) {
        validateSchedule(request);

        Map<UUID, SubjectEntity> subjects = new HashMap<>();
        Map<UUID, RoomEntity> rooms = new HashMap<>();
        Map<Set<UUID>, Set<AcademicGroupEntity>> groupsByIds = new HashMap<>();
        Map<Set<UUID>, Set<UserEntity>> lecturersByIds = new HashMap<>();

        List<GroupClassEntity> groupClasses = new ArrayList<>();
        for (ScheduleGroupClassDTO groupClassDefinition : request.groupClasses()) {
            SubjectEntity subject = subjects.computeIfAbsent(
                    groupClassDefinition.subjectId(),
                    subjectService::getById
            );
            RoomEntity room = rooms.computeIfAbsent(
                    groupClassDefinition.roomId(),
                    roomService::getById
            );
            Set<AcademicGroupEntity> groups = groupsByIds.computeIfAbsent(
                    groupClassDefinition.groupIds(),
                    academicGroupService::getAllByIds
            );
            Set<UserEntity> lecturers = lecturersByIds.computeIfAbsent(
                    groupClassDefinition.lecturerIds(),
                    userService::getLecturersByIds
            );

            groupClasses.add(buildRecurringGroupClass(
                    groupClassDefinition,
                    request.startDate(),
                    request.endDate(),
                    subject,
                    room,
                    groups,
                    lecturers
            ));
        }

        return groupClassRepository.saveAll(groupClasses)
                .stream()
                .map(groupClassMapper::toDto)
                .sorted(Comparator
                        .comparing(GroupClassService::firstSlotDate,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(GroupClassResponseDTO::startTime))
                .toList();
    }

    @Transactional
    public GroupClassResponseDTO createGroupClass(CreateGroupClassRequestDTO request) {
        validateGroupClass(request);

        SubjectEntity subject = subjectService.getById(request.subjectId());
        RoomEntity room = roomService.getById(request.roomId());
        Set<AcademicGroupEntity> groups = academicGroupService.getAllByIds(request.groupIds());
        Set<UserEntity> lecturers = userService.getLecturersByIds(request.lecturerIds());

        GroupClassEntity groupClass = GroupClassEntity.builder()
                .subject(subject)
                .room(room)
                .groups(new HashSet<>(groups))
                .lecturers(new HashSet<>(lecturers))
                .startTime(request.startTime())
                .endTime(request.endTime())
                .oneTime(request.oneTime())
                .build();

        for (CreateClassSlotRequestDTO slotDefinition : request.slots()) {
            ClassSlotEntity slot = ClassSlotEntity.builder()
                    .classDate(slotDefinition.classDate())
                    .msTeamsCode(slotDefinition.msTeamsCode())
                    .build();
            groupClass.addSlot(slot);
        }

        return groupClassMapper.toDto(groupClassRepository.save(groupClass));
    }

    @Transactional
    public GroupClassResponseDTO updateGroupClass(UUID id, UpdateGroupClassRequestDTO request) {
        if (Objects.nonNull(request.dateFrom()) && Objects.nonNull(request.slot())) {
            throw new InvalidScheduleException(ExceptionErrorConstants.UPDATE_DATE_FROM_AND_SLOT_TOGETHER);
        }

        GroupClassEntity groupClass = getGroupClassOrThrow(id);

        LocalTime startTime = request.startTime();
        LocalTime endTime = request.endTime();

        validateTimeRange(startTime, endTime);

        ClassData classDataForUpdate = new ClassData(
                subjectService.getById(request.subjectId()),
                roomService.getById(request.roomId()),
                new HashSet<>(academicGroupService.getAllByIds(request.groupIds())),
                new HashSet<>(userService.getLecturersByIds(request.lecturerIds())),
                startTime,
                endTime
        );

        LocalDate dateFrom = request.dateFrom();

        if (Objects.nonNull(dateFrom)) {
            return splitGroupClassFromDate(groupClass, classDataForUpdate, dateFrom);
        }

        ClassSlotDTO slot = request.slot();

        if (Objects.nonNull(slot)) {
            return updateSlotOfGroupClass(groupClass, classDataForUpdate, slot);
        }

        applyClassData(groupClass, classDataForUpdate);

        return groupClassMapper.toDto(groupClass);
    }

    @Transactional
    public void deleteGroupClass(UUID id) {
        GroupClassEntity groupClass = getGroupClassOrThrow(id);

        groupClassRepository.delete(groupClass);
    }

    @Transactional
    public GroupClassResponseDTO createClassSlot(
            UUID groupClassId,
            CreateClassSlotRequestDTO request
    ) {
        GroupClassEntity groupClass = getGroupClassOrThrow(groupClassId);

        if (groupClass.isOneTime() && classSlotRepository.existsByGroupClassId(groupClassId)) {
            throw new ClassSlotConflictException(
                    ExceptionErrorConstants.ONE_TIME_CLASS_ALREADY_HAS_SLOT.formatted(groupClassId)
            );
        }

        if (classSlotRepository.existsByGroupClassIdAndClassDate(groupClassId, request.classDate())) {
            throw new ClassSlotConflictException(
                    ExceptionErrorConstants.CLASS_SLOT_ALREADY_EXISTS.formatted(groupClassId, request.classDate())
            );
        }

        ClassSlotEntity slot = ClassSlotEntity.builder()
                .classDate(request.classDate())
                .msTeamsCode(request.msTeamsCode())
                .build();

        groupClass.addSlot(slot);
        classSlotRepository.save(slot);

        return groupClassMapper.toDto(groupClass);
    }

    @Transactional
    public Optional<GroupClassResponseDTO> deleteClassSlot(UUID slotId) {
        ClassSlotEntity slot = classSlotRepository.findById(slotId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ExceptionErrorConstants.SLOT_NOT_FOUND.formatted(slotId)
                ));
        GroupClassEntity groupClass = slot.getGroupClass();

        return removeSlotsAndCleanUp(groupClass, List.of(slot));
    }

    @Transactional
    public Optional<GroupClassResponseDTO> deleteClassSlotsFromDate(UUID groupClassId, LocalDate from) {
        GroupClassEntity groupClass = getGroupClassOrThrow(groupClassId);

        return removeSlotsAndCleanUp(groupClass, selectSlotsFromDate(groupClass, from));
    }

    private Optional<GroupClassResponseDTO> removeSlotsAndCleanUp(
            GroupClassEntity groupClass,
            List<ClassSlotEntity> slots
    ) {
        slots.forEach(groupClass::removeSlot);

        if (groupClass.getSlots().isEmpty()) {
            groupClassRepository.delete(groupClass);
            return Optional.empty();
        }

        return Optional.of(groupClassMapper.toDto(groupClass));
    }

    private List<ClassSlotEntity> selectSlotsFromDate(GroupClassEntity groupClass, LocalDate from) {
        List<ClassSlotEntity> slots = groupClass.getSlots().stream()
                .filter(slot -> !slot.getClassDate().isBefore(from))
                .toList();
        if (slots.isEmpty()) {
            throw new ResourceNotFoundException(
                    ExceptionErrorConstants.NO_SLOTS_FROM_DATE.formatted(groupClass.getId(), from)
            );
        }

        return slots;
    }

    private GroupClassEntity getGroupClassOrThrow(UUID groupClassId) {
        return groupClassRepository.findById(groupClassId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ExceptionErrorConstants.GROUP_CLASS_NOT_FOUND.formatted(groupClassId)
                ));
    }

    private GroupClassResponseDTO splitGroupClassFromDate(
            GroupClassEntity groupClass,
            ClassData classDataForUpdate,
            LocalDate dateFrom
    ) {
        List<ClassSlotEntity> slotsToMove = selectSlotsFromDate(groupClass, dateFrom);

        GroupClassEntity newGroupClass = buildGroupClass(classDataForUpdate, false);
        slotsToMove.forEach(slot -> newGroupClass.addSlot(copySlot(slot.getClassDate(), slot.getMsTeamsCode())));
        slotsToMove.forEach(groupClass::removeSlot);

        return saveNewGroupClassAndCleanUp(groupClass, newGroupClass);
    }

    private GroupClassResponseDTO updateSlotOfGroupClass(
            GroupClassEntity groupClass,
            ClassData classDataForUpdate,
            ClassSlotDTO slotRequest
    ) {
        ClassSlotEntity slot = getSlotByIdOrThrow(groupClass, slotRequest.id());
        LocalDate newDate = parseSlotDate(slotRequest.date());

        boolean sameData = hasSameData(groupClass, classDataForUpdate);

        if (groupClass.isOneTime() || sameData) {
            if (!sameData) {
                applyClassData(groupClass, classDataForUpdate);
            }

            boolean dateChanged = !newDate.equals(slot.getClassDate());
            if (dateChanged && classSlotRepository.existsByGroupClassIdAndClassDate(groupClass.getId(), newDate)) {
                throw new ClassSlotConflictException(
                        ExceptionErrorConstants.CLASS_SLOT_ALREADY_EXISTS.formatted(groupClass.getId(), newDate)
                );
            }
            slot.setClassDate(newDate);
            slot.setMsTeamsCode(slotRequest.msTeamsCode());

            return groupClassMapper.toDto(groupClass);
        }

        GroupClassEntity newGroupClass = buildGroupClass(classDataForUpdate, true);
        newGroupClass.addSlot(copySlot(newDate, slotRequest.msTeamsCode()));
        groupClass.removeSlot(slot);

        return saveNewGroupClassAndCleanUp(groupClass, newGroupClass);
    }

    private GroupClassResponseDTO saveNewGroupClassAndCleanUp(
            GroupClassEntity oldGroupClass,
            GroupClassEntity newGroupClass
    ) {
        GroupClassEntity saved = groupClassRepository.save(newGroupClass);

        if (oldGroupClass.getSlots().isEmpty()) {
            groupClassRepository.delete(oldGroupClass);
        }

        return groupClassMapper.toDto(saved);
    }

    private GroupClassEntity buildGroupClass(ClassData classData, boolean oneTime) {
        return GroupClassEntity.builder()
                .subject(classData.subject())
                .room(classData.room())
                .groups(new HashSet<>(classData.groups()))
                .lecturers(new HashSet<>(classData.lecturers()))
                .startTime(classData.startTime())
                .endTime(classData.endTime())
                .oneTime(oneTime)
                .build();
    }

    private void applyClassData(GroupClassEntity groupClass, ClassData dataToApply) {
        groupClass.setSubject(dataToApply.subject());
        groupClass.setRoom(dataToApply.room());
        groupClass.setGroups(new HashSet<>(dataToApply.groups()));
        groupClass.setLecturers(new HashSet<>(dataToApply.lecturers()));
        groupClass.setStartTime(dataToApply.startTime());
        groupClass.setEndTime(dataToApply.endTime());
    }

    private boolean hasSameData(GroupClassEntity groupClass, ClassData classDataForUpdate) {
        return Objects.equals(groupClass.getSubject().getId(), classDataForUpdate.subject().getId())
                && Objects.equals(groupClass.getRoom().getId(), classDataForUpdate.room().getId())
                && Objects.equals(idsOf(groupClass.getGroups(), AcademicGroupEntity::getId),
                        idsOf(classDataForUpdate.groups(), AcademicGroupEntity::getId))
                && Objects.equals(idsOf(groupClass.getLecturers(), UserEntity::getId),
                        idsOf(classDataForUpdate.lecturers(), UserEntity::getId))
                && Objects.equals(groupClass.getStartTime(), classDataForUpdate.startTime())
                && Objects.equals(groupClass.getEndTime(), classDataForUpdate.endTime());
    }

    private <T> Set<UUID> idsOf(Set<T> entities, Function<T, UUID> idGetter) {
        return entities.stream().map(idGetter).collect(Collectors.toSet());
    }

    private ClassSlotEntity copySlot(LocalDate classDate, String msTeamsCode) {
        return ClassSlotEntity.builder()
                .classDate(classDate)
                .msTeamsCode(msTeamsCode)
                .build();
    }

    private ClassSlotEntity getSlotByIdOrThrow(GroupClassEntity groupClass, UUID slotId) {
        return groupClass.getSlots().stream()
                .filter(existingSlot -> Objects.equals(existingSlot.getId(), slotId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        ExceptionErrorConstants.CLASS_SLOT_ID_NOT_FOUND.formatted(groupClass.getId(), slotId)
                ));
    }

    private static String firstSlotDate(GroupClassResponseDTO groupClass) {
        return groupClass.slots().stream().map(ClassSlotDTO::date).min(Comparator.naturalOrder()).orElse(null);
    }

    private LocalDate parseSlotDate(String date) {
        try {
            return LocalDate.parse(date);
        } catch (DateTimeParseException e) {
            throw new InvalidScheduleException(ExceptionErrorConstants.INVALID_SLOT_DATE.formatted(date));
        }
    }

    private record ClassData(
            SubjectEntity subject,
            RoomEntity room,
            Set<AcademicGroupEntity> groups,
            Set<UserEntity> lecturers,
            LocalTime startTime,
            LocalTime endTime
    ) {
    }

    private GroupClassEntity buildRecurringGroupClass(
            ScheduleGroupClassDTO definition,
            LocalDate startDate,
            LocalDate endDate,
            SubjectEntity subject,
            RoomEntity room,
            Set<AcademicGroupEntity> groups,
            Set<UserEntity> lecturers
    ) {
        GroupClassEntity groupClass = GroupClassEntity.builder()
                .subject(subject)
                .room(room)
                .groups(new HashSet<>(groups))
                .lecturers(new HashSet<>(lecturers))
                .startTime(definition.startTime())
                .endTime(definition.endTime())
                .oneTime(false)
                .build();

        LocalDate date = startDate.with(TemporalAdjusters.nextOrSame(definition.weekDay()));
        while (!date.isAfter(endDate)) {
            ClassSlotEntity slot = ClassSlotEntity.builder()
                    .classDate(date)
                    .build();
            groupClass.addSlot(slot);

            date = date.plusWeeks(1);
        }

        return groupClass;
    }

    private void validateTimeRange(LocalTime startTime, LocalTime endTime) {
        if (!endTime.isAfter(startTime)) {
            throw new InvalidScheduleException(
                    ExceptionErrorConstants.SCHEDULE_SLOT_END_TIME_NOT_AFTER_START_TIME.formatted(endTime, startTime)
            );
        }
    }

    private void validateGroupClass(CreateGroupClassRequestDTO request) {
        validateTimeRange(request.startTime(), request.endTime());

        if (request.oneTime() && request.slots().size() > 1) {
            throw new InvalidScheduleException(
                    ExceptionErrorConstants.ONE_TIME_CLASS_MULTIPLE_SLOTS.formatted(request.slots().size())
            );
        }

        Set<LocalDate> seenDates = new HashSet<>();
        List<LocalDate> repeatedDates = request.slots().stream()
                .map(CreateClassSlotRequestDTO::classDate)
                .filter(date -> !seenDates.add(date))
                .distinct()
                .sorted()
                .toList();
        if (!repeatedDates.isEmpty()) {
            throw new InvalidScheduleException(ExceptionErrorConstants.DUPLICATE_SLOT_DATES.formatted(repeatedDates));
        }
    }

    private void validateSchedule(CreateScheduleRequestDTO request) {
        LocalDate startDate = request.startDate();
        LocalDate endDate = request.endDate();

        if (endDate.isBefore(startDate)) {
            throw new InvalidScheduleException(
                    ExceptionErrorConstants.SCHEDULE_END_DATE_BEFORE_START_DATE
                            .formatted(endDate, startDate)
            );
        }

        if (endDate.isAfter(startDate.plusMonths(MAX_SCHEDULE_RANGE_IN_MONTHS))) {
            throw new InvalidScheduleException(
                    ExceptionErrorConstants.SCHEDULE_DATE_RANGE_TOO_LONG.formatted(
                            startDate, endDate, MAX_SCHEDULE_RANGE_IN_MONTHS
                    )
            );
        }

        request.groupClasses()
                .forEach(groupClass -> validateTimeRange(groupClass.startTime(), groupClass.endTime()));
    }

    private void validateSearchCriteria(GroupClassSearchCriteria criteria) {
        if (Objects.nonNull(criteria.startDate())
                && Objects.nonNull(criteria.endDate())
                && criteria.endDate().isBefore(criteria.startDate())) {
            throw new InvalidScheduleException(
                    ExceptionErrorConstants.SCHEDULE_SEARCH_END_DATE_BEFORE_START_DATE
                            .formatted(criteria.endDate(), criteria.startDate())
            );
        }

        if (Objects.nonNull(criteria.buildingId())) {
            buildingService.getById(criteria.buildingId());
        }
        if (Objects.nonNull(criteria.studyId())) {
            studiesService.getById(criteria.studyId());
        }
        if (Objects.nonNull(criteria.semesterId())) {
            semesterService.getById(criteria.semesterId());
        }
        if (Objects.nonNull(criteria.groupIds()) && !criteria.groupIds().isEmpty()) {
            academicGroupService.getAllByIds(criteria.groupIds());
        }
        if (Objects.nonNull(criteria.userEmail())) {
            userService.existsByEmail(criteria.userEmail());
        }
    }
}
