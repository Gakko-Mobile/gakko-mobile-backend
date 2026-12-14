package com.gakkomobile.schedule.subject;

import com.gakkomobile.schedule.subject.dto.SubjectResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("api/v1/subjects")
@RequiredArgsConstructor
public class SubjectController {
    private final SubjectService subjectService;

    @GetMapping
    public ResponseEntity<Page<SubjectResponseDTO>> searchSubjects(
            @RequestParam(name = "nameOrCodeSearch", required = false) String nameOrCodeSearch,
            @PageableDefault(size = 20, sort = "name") Pageable pageable
    ) {
        return ResponseEntity.ok(subjectService.searchSubjects(nameOrCodeSearch, pageable));
    }
}
