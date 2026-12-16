package com.smartlab.business.security;

public record UserPrincipal(
        Long userId,
        String email,
        String name,
        String role,
        Long departmentId,
        String departmentCode
) {}
