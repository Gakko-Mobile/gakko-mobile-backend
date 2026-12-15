package com.gakkomobile.security.auth.dto;

public record AuthResponseDTO(
        String accessToken,
        String refreshToken
) {}
