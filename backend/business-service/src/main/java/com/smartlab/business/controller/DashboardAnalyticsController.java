package com.smartlab.business.controller;

import com.smartlab.business.dto.ApiResponse;
import com.smartlab.business.dto.DashboardAiDtos.*;
import com.smartlab.business.security.SecurityUtils;
import com.smartlab.business.service.PredictiveAnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/business")
public class DashboardAnalyticsController {

    private final PredictiveAnalyticsService analyticsService;

    public DashboardAnalyticsController(PredictiveAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard/public/telemetry")
    public ResponseEntity<ApiResponse<TelemetryDto>> publicTelemetry() {
        return ResponseEntity.ok(ApiResponse.ok("Live predictive telemetry computed", analyticsService.computeTelemetry()));
    }

    @GetMapping("/analytics/admin-dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<TelemetryDto>> adminAnalyticsDashboard(
            @RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(ApiResponse.ok("Admin predictive analytics computed from live records",
                analyticsService.computeScopedTelemetry(departmentId)));
    }

    @GetMapping("/analytics/department")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<TelemetryDto>> departmentAnalytics(
            @RequestParam(required = false) Long departmentId) {
        Long scopedDeptId = SecurityUtils.resolveScopedDepartment(SecurityUtils.currentUser(), departmentId);
        return ResponseEntity.ok(ApiResponse.ok("Department analytics computed from live records",
                analyticsService.computeScopedTelemetry(scopedDeptId)));
    }

    @GetMapping("/dashboard/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AdminDashboardSummaryDto>> adminDashboard() {
        return ResponseEntity.ok(ApiResponse.ok("Admin dashboard summary fetched", analyticsService.getAdminDashboard()));
    }

    @GetMapping("/dashboard/faculty")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<FacultyDashboardSummaryDto>> facultyDashboard() {
        return ResponseEntity.ok(ApiResponse.ok("Faculty dashboard summary fetched",
                analyticsService.getFacultyDashboard(SecurityUtils.currentUser())));
    }

    @GetMapping("/dashboard/student")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<StudentDashboardSummaryDto>> studentDashboard() {
        return ResponseEntity.ok(ApiResponse.ok("Student dashboard summary fetched",
                analyticsService.getStudentDashboard(SecurityUtils.currentUser())));
    }
}
