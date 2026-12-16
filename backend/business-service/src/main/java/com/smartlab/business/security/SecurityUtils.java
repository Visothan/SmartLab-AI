package com.smartlab.business.security;

import com.smartlab.business.exception.DepartmentIsolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {}

    public static UserPrincipal currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            throw new AccessDeniedException("Unauthenticated access");
        }
        return principal;
    }

    public static boolean isAdmin(UserPrincipal user) {
        return "ADMIN".equalsIgnoreCase(user.role());
    }

    public static void assertSameDepartmentOrAdmin(UserPrincipal user, Long targetDepartmentId, String message) {
        if (isAdmin(user)) {
            return;
        }
        if (user.departmentId() == null || !user.departmentId().equals(targetDepartmentId)) {
            throw new DepartmentIsolationException(message);
        }
    }

    public static Long resolveScopedDepartment(UserPrincipal user, Long requestedDepartmentId) {
        if (isAdmin(user)) {
            return requestedDepartmentId;
        }
        if (user.departmentId() == null) {
            throw new DepartmentIsolationException("Authenticated account is not bound to a department");
        }
        if (requestedDepartmentId != null && !requestedDepartmentId.equals(user.departmentId())) {
            throw new DepartmentIsolationException("Cross-department access is forbidden");
        }
        return user.departmentId();
    }
}
