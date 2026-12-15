package com.gakkomobile.schedule.studies;

import com.gakkomobile.schedule.studies.dto.StudiesResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("api/v1/studies")
@RequiredArgsConstructor
public class StudiesController {
    private final StudiesService studiesService;

    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'EMPLOYEE', 'ADMIN', 'LECTURER')")
    public ResponseEntity<Page<StudiesResponseDTO>> getAll(
            @PageableDefault(size = 20, sort = "name") Pageable pageable
    ) {
        return ResponseEntity.ok(studiesService.getAll(pageable));
    }
}