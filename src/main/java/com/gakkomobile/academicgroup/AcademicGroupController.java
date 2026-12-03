package com.gakkomobile.academicgroup;

import com.gakkomobile.academicgroup.dto.AcademicGroupEntryResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("api/v1/academic-groups")
@RequiredArgsConstructor
public class AcademicGroupController {
    private final AcademicGroupService academicGroupService;

    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'EMPLOYEE', 'ADMIN', 'LECTURER')")
    public ResponseEntity<Page<AcademicGroupEntryResponseDTO>> searchGroups(
            @RequestParam(name = "studies-id", required = false) UUID studiesId,
            @RequestParam(name = "academic-year", required = false) String academicYear,
            @RequestParam(name = "semester-id", required = false) UUID semesterId,
            @PageableDefault(size = 20, sort = "name") Pageable pageable
    ) {
        return ResponseEntity.ok(academicGroupService.searchGroups(
                studiesId,
                academicYear,
                semesterId,
                pageable
        ));
    }
}
