package com.gakkomobile.security.user.dto;

import com.gakkomobile.security.user.AppLanguage;
import jakarta.validation.constraints.NotNull;

public record UpdateAppLanguageRequestDTO(
        @NotNull
        AppLanguage language
) {
}
