package com.gakkomobile.schedule.groupclass;

import com.gakkomobile.schedule.groupclass.dto.CreateClassSlotRequestDTO;
import com.gakkomobile.schedule.groupclass.dto.CreateGroupClassRequestDTO;
import com.gakkomobile.schedule.groupclass.dto.CreateScheduleRequestDTO;
import com.gakkomobile.schedule.groupclass.dto.GroupClassEntryResponseDTO;
import com.gakkomobile.schedule.groupclass.dto.GroupClassResponseDTO;
import com.gakkomobile.schedule.groupclass.dto.UpdateGroupClassRequestDTO;
import com.gakkomobile.schedule.subject.SubjectType;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("api/v1/group-classes")
@RequiredArgsConstructor
public class GroupClassController {
    private final GroupClassService groupClassService;

    @GetMapping("/slots")
    @PreAuthorize("hasAnyRole('STUDENT', 'EMPLOYEE', 'ADMIN', 'LECTURER')")
    public ResponseEntity<Page<GroupClassEntryResponseDTO>> searchGroupClasses(
            @RequestParam(name = "startDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(name = "endDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(name = "buildingId", required = false) UUID buildingId,
            @RequestParam(name = "studyId", required = false) UUID studyId,
            @RequestParam(name = "semesterId", required = false) UUID semesterId,
            @RequestParam(name = "groupIds", required = false) Set<UUID> groupIds,
            @RequestParam(name = "classTypes", required = false) Set<SubjectType> classTypes,
            @RequestParam(name = "userEmail", required = false) String userEmail,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        GroupClassSearchCriteria criteria = new GroupClassSearchCriteria(
                startDate,
                endDate,
                buildingId,
                studyId,
                semesterId,
                groupIds,
                classTypes,
                userEmail
        );

        return ResponseEntity.ok(groupClassService.searchGroupClasses(criteria, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT', 'EMPLOYEE', 'ADMIN', 'LECTURER')")
    public ResponseEntity<GroupClassResponseDTO> getGroupClass(@PathVariable UUID id) {
        return ResponseEntity.ok(groupClassService.getGroupClass(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
    public ResponseEntity<GroupClassResponseDTO> createGroupClass(
            @Valid @RequestBody CreateGroupClassRequestDTO request
    ) {
        GroupClassResponseDTO responseBody = groupClassService.createGroupClass(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(responseBody);
    }

    @PostMapping("/schedule")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
    public ResponseEntity<List<GroupClassResponseDTO>> createSchedule(
            @Valid @RequestBody CreateScheduleRequestDTO request
    ) {
        List<GroupClassResponseDTO> responseBody = groupClassService.createSchedule(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(responseBody);
    }

    @PostMapping("/{id}/slots")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
    public ResponseEntity<GroupClassResponseDTO> createClassSlot(
            @PathVariable UUID id,
            @Valid @RequestBody CreateClassSlotRequestDTO request
    ) {
        GroupClassResponseDTO responseBody = groupClassService.createClassSlot(id, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(responseBody);
    }

    @DeleteMapping("/{id}/slots")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
    public ResponseEntity<GroupClassResponseDTO> deleteClassSlotsFromDate(
            @PathVariable UUID id,
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from
    ) {
        return groupClassService.deleteClassSlotsFromDate(id, from)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @DeleteMapping("/slots/{id}")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
    public ResponseEntity<GroupClassResponseDTO> deleteClassSlot(@PathVariable UUID id) {
        return groupClassService.deleteClassSlot(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
    public ResponseEntity<GroupClassResponseDTO> updateGroupClass(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateGroupClassRequestDTO request
    ) {
        return ResponseEntity.ok(groupClassService.updateGroupClass(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
    public ResponseEntity<Void> deleteGroupClass(@PathVariable UUID id) {
        groupClassService.deleteGroupClass(id);

        return ResponseEntity.noContent().build();
    }
}
