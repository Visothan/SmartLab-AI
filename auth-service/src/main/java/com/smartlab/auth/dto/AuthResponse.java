package com.smartlab.auth.dto;

import com.smartlab.auth.entity.UserRole;

public record AuthResponse(
        String token,
        String refreshToken,
        Long userId,
        String name,
        String email,
        UserRole role,
        Long departmentId,
        String departmentCode
) {}
