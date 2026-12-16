package com.smartlab.business.controller;

import com.smartlab.business.dto.ApiResponse;
import com.smartlab.business.dto.FaultMaintenanceDtos.*;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.entity.enums.MaintenanceStatus;
import com.smartlab.business.security.SecurityUtils;
import com.smartlab.business.service.FaultMaintenanceService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/business/maintenance")
public class MaintenanceController {

    private final FaultMaintenanceService faultMaintenanceService;

    public MaintenanceController(FaultMaintenanceService faultMaintenanceService) {
        this.faultMaintenanceService = faultMaintenanceService;
    }

    @GetMapping("/all")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<PagedResponse<MaintenanceDto>>> list(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long technicianId,
            @RequestParam(required = false) MaintenanceStatus status,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "scheduledDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Maintenance records fetched",
                faultMaintenanceService.searchMaintenance(
                        SecurityUtils.currentUser(), departmentId, technicianId, status, search, pageable)));
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<MaintenanceDashboardDto>> dashboard(
            @RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(ApiResponse.ok("Maintenance dashboard fetched",
                faultMaintenanceService.getMaintenanceDashboard(SecurityUtils.currentUser(), departmentId)));
    }

    @GetMapping("/my-tasks")
    @PreAuthorize("hasAnyRole('TECHNICIAN', 'ADMIN')")
    public ResponseEntity<ApiResponse<PagedResponse<MaintenanceDto>>> myTasks(
            @RequestParam(required = false) Long technicianId,
            @RequestParam(required = false) MaintenanceStatus status,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "scheduledDate", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Technician tasks fetched",
                faultMaintenanceService.getMyTechnicianTasks(
                        SecurityUtils.currentUser(), technicianId, status, search, pageable)));
    }

    @PostMapping("/schedule")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<MaintenanceDto>> schedule(@Valid @RequestBody ScheduleMaintenanceRequest request) {
        MaintenanceDto created = faultMaintenanceService.scheduleMaintenance(request, SecurityUtils.currentUser());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Maintenance scheduled", created));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<MaintenanceDto>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateMaintenanceStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Maintenance status updated",
                faultMaintenanceService.updateStatus(id, request, SecurityUtils.currentUser())));
    }

    @PatchMapping("/{id}/progress")
    @PreAuthorize("hasAnyRole('TECHNICIAN', 'ADMIN')")
    public ResponseEntity<ApiResponse<MaintenanceDto>> updateProgress(
            @PathVariable Long id,
            @Valid @RequestBody TechnicianProgressRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Repair progress logged",
                faultMaintenanceService.updateRepairProgress(id, request, SecurityUtils.currentUser())));
    }

    @PostMapping("/{id}/submit-repair")
    @PreAuthorize("hasAnyRole('TECHNICIAN', 'ADMIN')")
    public ResponseEntity<ApiResponse<MaintenanceDto>> submitRepair(
            @PathVariable Long id,
            @Valid @RequestBody SubmitRepairRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Repair submitted for authorized verification",
                faultMaintenanceService.submitRepairCompletion(id, request, SecurityUtils.currentUser())));
    }

    @PostMapping("/{id}/verify")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<MaintenanceDto>> verify(
            @PathVariable Long id,
            @RequestBody(required = false) @Valid VerifyMaintenanceRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Repair verified and equipment restored to AVAILABLE",
                faultMaintenanceService.verifyAndRestoreEquipment(id, request, SecurityUtils.currentUser())));
    }

    @PatchMapping("/{id}/complete")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<MaintenanceDto>> complete(
            @PathVariable Long id,
            @Valid @RequestBody CompleteMaintenanceRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Maintenance completed and equipment restored to AVAILABLE",
                faultMaintenanceService.completeMaintenance(id, request, SecurityUtils.currentUser())));
    }

    @PostMapping("/preventive/reminders")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> dispatchReminders() {
        int count = faultMaintenanceService.dispatchPreventiveReminders(SecurityUtils.currentUser());
        return ResponseEntity.ok(ApiResponse.ok("Preventive maintenance reminders dispatched", Map.of("sentCount", count)));
    }
}
