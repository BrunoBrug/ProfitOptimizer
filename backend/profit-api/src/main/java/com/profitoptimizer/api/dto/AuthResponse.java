package com.profitoptimizer.api.dto;

public record AuthResponse(
    String accessToken,
    String refreshToken,
    Long userId,
    Long orgId,
    String role,
    String name
) {}
