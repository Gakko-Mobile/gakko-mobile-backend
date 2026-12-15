package com.gakkomobile.security.user;

import com.gakkomobile.security.user.dto.UpdateAppLanguageRequestDTO;
import com.gakkomobile.security.user.dto.UserEntryResponseDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("api/v1/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'EMPLOYEE', 'ADMIN', 'LECTURER')")
    public ResponseEntity<Page<UserEntryResponseDTO>> searchUsers(
            @AuthenticationPrincipal UserEntity user,
            @RequestParam(name = "nameOrIndexSearch", required = false) String nameIndexSearch,
            @RequestParam(name = "role", required = false) Role selectedRole,
            @PageableDefault(size = 20, sort = {"lastName", "firstName"}) Pageable pageable
    ) {
        return ResponseEntity.ok(userService.searchUsers(
                user.getRole(),
                nameIndexSearch,
                selectedRole,
                pageable
        ));
    }

    @PatchMapping("/me/language")
    public ResponseEntity<Void> updateAppLanguage(
            @AuthenticationPrincipal UserEntity user,
            @Valid @RequestBody UpdateAppLanguageRequestDTO request
    ) {

        userService.updateAppLanguage(user.getId(), request.language());
        return ResponseEntity.noContent().build();
    }
}
