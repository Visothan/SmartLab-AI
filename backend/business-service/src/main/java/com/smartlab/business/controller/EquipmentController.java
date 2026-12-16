package com.smartlab.business.controller;

import com.smartlab.business.dto.ApiResponse;
import com.smartlab.business.dto.BookingDtos.BookingDto;
import com.smartlab.business.dto.CsvDtos.CsvImportResultDto;
import com.smartlab.business.dto.EquipmentDtos.*;
import com.smartlab.business.dto.FaultMaintenanceDtos.FaultReportDto;
import com.smartlab.business.dto.FaultMaintenanceDtos.MaintenanceDto;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.entity.enums.EquipmentStatus;
import com.smartlab.business.security.SecurityUtils;
import com.smartlab.business.service.CsvImportExportService;
import com.smartlab.business.service.EquipmentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/business/equipments")
public class EquipmentController {

    private final EquipmentService equipmentService;
    private final CsvImportExportService csvService;

    public EquipmentController(EquipmentService equipmentService, CsvImportExportService csvService) {
        this.equipmentService = equipmentService;
        this.csvService = csvService;
    }

    @GetMapping("/available-for-student")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<PagedResponse<EquipmentDto>>> availableForStudent(
            @RequestParam(required = false) Long labId,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Department available equipment catalog fetched",
                equipmentService.getStudentCatalog(SecurityUtils.currentUser(), true, labId, category, search, pageable)));
    }

    @GetMapping("/student-catalog")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<PagedResponse<EquipmentDto>>> studentCatalog(
            @RequestParam(defaultValue = "false") boolean onlyAvailable,
            @RequestParam(required = false) Long labId,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Department equipment catalog fetched",
                equipmentService.getStudentCatalog(SecurityUtils.currentUser(), onlyAvailable, labId, category, search, pageable)));
    }

    @GetMapping("/all")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<PagedResponse<EquipmentDto>>> searchAll(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long labId,
            @RequestParam(required = false) EquipmentStatus status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Equipment inventory fetched",
                equipmentService.searchAll(SecurityUtils.currentUser(), departmentId, labId, status, category, search, pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<EquipmentDto>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Equipment fetched",
                equipmentService.getById(id, SecurityUtils.currentUser())));
    }

    @GetMapping("/{id}/bookings")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<PagedResponse<BookingDto>>> bookingHistory(
            @PathVariable Long id,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Equipment booking history fetched",
                equipmentService.getBookingHistory(id, SecurityUtils.currentUser(), pageable)));
    }

    @GetMapping("/{id}/faults")
    public ResponseEntity<ApiResponse<PagedResponse<FaultReportDto>>> faultHistory(
            @PathVariable Long id,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Equipment fault history fetched",
                equipmentService.getFaultHistory(id, SecurityUtils.currentUser(), pageable)));
    }

    @GetMapping("/{id}/maintenance")
    public ResponseEntity<ApiResponse<PagedResponse<MaintenanceDto>>> maintenanceHistory(
            @PathVariable Long id,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Equipment maintenance history fetched",
                equipmentService.getMaintenanceHistory(id, SecurityUtils.currentUser(), pageable)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<EquipmentDto>> create(@Valid @RequestBody EquipmentRequest request) {
        EquipmentDto created = equipmentService.create(request, SecurityUtils.currentUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Equipment created", created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<EquipmentDto>> update(
            @PathVariable Long id,
            @Valid @RequestBody EquipmentRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Equipment updated",
                equipmentService.update(id, request, SecurityUtils.currentUser())));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<EquipmentDto>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateEquipmentStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Equipment status updated",
                equipmentService.updateStatus(id, request.status(), SecurityUtils.currentUser())));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteSafely(@PathVariable Long id) {
        equipmentService.deleteSafely(id, SecurityUtils.currentUser());
        return ResponseEntity.ok(ApiResponse.ok("Equipment deleted successfully", null));
    }

    @PostMapping(value = "/import-csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CsvImportResultDto>> importCsv(@RequestParam("file") MultipartFile file) {
        CsvImportResultDto result = csvService.importEquipment(file, SecurityUtils.currentUser());
        return ResponseEntity.ok(ApiResponse.ok("Equipment CSV import processed", result));
    }

    @GetMapping(value = "/export-csv", produces = "text/csv")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<String> exportCsv(@RequestParam(required = false) Long departmentId) {
        Long scopedDeptId = SecurityUtils.resolveScopedDepartment(SecurityUtils.currentUser(), departmentId);
        String csv = csvService.exportEquipmentCsv(scopedDeptId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=equipment.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}
