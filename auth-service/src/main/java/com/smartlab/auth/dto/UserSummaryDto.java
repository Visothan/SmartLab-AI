package com.smartlab.auth.dto;

import com.smartlab.auth.entity.UserRole;
import com.smartlab.auth.entity.UserStatus;
import java.time.Instant;

public record UserSummaryDto(
        Long userId,
        String name,
        String email,
        UserRole role,
        UserStatus status,
        Long departmentId,
        String departmentCode,
        boolean emailVerified,
        Instant createdAt
) {}
