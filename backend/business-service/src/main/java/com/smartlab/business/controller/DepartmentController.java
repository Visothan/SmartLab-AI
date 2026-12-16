package com.smartlab.business.controller;

import com.smartlab.business.dto.ApiResponse;
import com.smartlab.business.dto.DepartmentDtos.*;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.security.SecurityUtils;
import com.smartlab.business.service.DepartmentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/business/departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping("/public")
    public ResponseEntity<ApiResponse<PagedResponse<DepartmentDto>>> listPublic(
            @RequestParam(required = false) String search,
            @PageableDefault(size = 50, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Departments fetched", departmentService.list(search, pageable)));
    }

    @GetMapping("/all")
    public ResponseEntity<ApiResponse<PagedResponse<DepartmentDto>>> listAll(
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Departments fetched", departmentService.list(search, pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DepartmentDto>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Department fetched", departmentService.getById(id)));
    }

    @GetMapping("/{id}/stats")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<DepartmentStatsDto>> getStats(@PathVariable Long id) {
        var user = SecurityUtils.currentUser();
        SecurityUtils.assertSameDepartmentOrAdmin(user, id, "Cannot view statistics of another department");
        return ResponseEntity.ok(ApiResponse.ok("Department statistics fetched", departmentService.getStats(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DepartmentDto>> create(@Valid @RequestBody DepartmentRequest request) {
        DepartmentDto created = departmentService.create(request, SecurityUtils.currentUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Department created", created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DepartmentDto>> update(
            @PathVariable Long id,
            @Valid @RequestBody DepartmentRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Department updated",
                departmentService.update(id, request, SecurityUtils.currentUser())));
    }

    @PatchMapping("/{id}/hod")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DepartmentDto>> updateHod(
            @PathVariable Long id,
            @Valid @RequestBody UpdateHodRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("HOD assigned",
                departmentService.updateHod(id, request.hodName(), SecurityUtils.currentUser())));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DepartmentDto>> toggleStatus(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Department status updated",
                departmentService.toggleStatus(id, SecurityUtils.currentUser())));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteSafely(@PathVariable Long id) {
        departmentService.deleteSafely(id, SecurityUtils.currentUser());
        return ResponseEntity.ok(ApiResponse.ok("Department deleted successfully", null));
    }
}
