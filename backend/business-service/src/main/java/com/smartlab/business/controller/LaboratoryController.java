package com.smartlab.business.controller;

import com.smartlab.business.dto.ApiResponse;
import com.smartlab.business.dto.EquipmentDtos.EquipmentDto;
import com.smartlab.business.dto.LaboratoryDtos.*;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.security.SecurityUtils;
import com.smartlab.business.service.EquipmentService;
import com.smartlab.business.service.LaboratoryService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/business/laboratories")
public class LaboratoryController {

    private final LaboratoryService laboratoryService;
    private final EquipmentService equipmentService;

    public LaboratoryController(LaboratoryService laboratoryService, EquipmentService equipmentService) {
        this.laboratoryService = laboratoryService;
        this.equipmentService = equipmentService;
    }

    @GetMapping("/public")
    public ResponseEntity<ApiResponse<PagedResponse<LaboratoryDto>>> listPublic(
            @RequestParam(required = false) String search,
            @PageableDefault(size = 50, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Laboratories fetched", laboratoryService.listPublic(search, pageable)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<LaboratoryDto>>> listScoped(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Laboratories fetched",
                laboratoryService.listForUser(SecurityUtils.currentUser(), departmentId, search, pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<LaboratoryDto>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Laboratory fetched",
                laboratoryService.getById(id, SecurityUtils.currentUser())));
    }

    @GetMapping("/{id}/equipment")
    public ResponseEntity<ApiResponse<PagedResponse<EquipmentDto>>> getEquipmentInLab(
            @PathVariable Long id,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Laboratory equipment fetched",
                equipmentService.listByLaboratory(id, SecurityUtils.currentUser(), search, pageable)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<LaboratoryDto>> create(@Valid @RequestBody LaboratoryRequest request) {
        LaboratoryDto created = laboratoryService.create(request, SecurityUtils.currentUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Laboratory created", created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<LaboratoryDto>> update(
            @PathVariable Long id,
            @Valid @RequestBody LaboratoryRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Laboratory updated",
                laboratoryService.update(id, request, SecurityUtils.currentUser())));
    }

    @PatchMapping("/{id}/department")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<LaboratoryDto>> assignDepartment(
            @PathVariable Long id,
            @RequestBody Map<String, Long> body) {
        return ResponseEntity.ok(ApiResponse.ok("Laboratory department updated",
                laboratoryService.assignDepartment(id, body.get("departmentId"), SecurityUtils.currentUser())));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<LaboratoryDto>> toggleStatus(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Laboratory status updated",
                laboratoryService.toggleStatus(id, SecurityUtils.currentUser())));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteSafely(@PathVariable Long id) {
        laboratoryService.deleteSafely(id, SecurityUtils.currentUser());
        return ResponseEntity.ok(ApiResponse.ok("Laboratory deleted successfully", null));
    }
}
