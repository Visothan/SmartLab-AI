package com.smartlab.business.controller;

import com.smartlab.business.dto.ApiResponse;
import com.smartlab.business.dto.FaultMaintenanceDtos.*;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.entity.enums.FaultSeverity;
import com.smartlab.business.entity.enums.FaultStatus;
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

@RestController
@RequestMapping("/api/business/faults")
public class FaultController {

    private final FaultMaintenanceService faultMaintenanceService;

    public FaultController(FaultMaintenanceService faultMaintenanceService) {
        this.faultMaintenanceService = faultMaintenanceService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<FaultReportDto>> reportFault(@Valid @RequestBody CreateFaultRequest request) {
        FaultReportDto created = faultMaintenanceService.reportFault(request, SecurityUtils.currentUser());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Fault reported and equipment flagged as FAULTY", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<FaultReportDto>>> list(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(defaultValue = "false") boolean myReportsOnly,
            @RequestParam(required = false) FaultStatus status,
            @RequestParam(required = false) FaultSeverity severity,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Fault reports fetched",
                faultMaintenanceService.searchFaults(
                        SecurityUtils.currentUser(), departmentId, myReportsOnly, status, severity, category, search, pageable)));
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<MaintenanceDto>> assignTechnician(
            @PathVariable Long id,
            @Valid @RequestBody AssignFaultRequest request) {
        MaintenanceDto created = faultMaintenanceService.assignTechnician(id, request, SecurityUtils.currentUser());
        return ResponseEntity.ok(ApiResponse.ok("Technician assigned and maintenance scheduled", created));
    }

    @PostMapping("/{id}/resolve")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<FaultReportDto>> resolveFault(
            @PathVariable Long id,
            @Valid @RequestBody ResolveFaultRequest request) {
        FaultReportDto resolved = faultMaintenanceService.resolveFault(id, request, SecurityUtils.currentUser());
        return ResponseEntity.ok(ApiResponse.ok("Fault resolved and equipment restored to AVAILABLE", resolved));
    }
}
