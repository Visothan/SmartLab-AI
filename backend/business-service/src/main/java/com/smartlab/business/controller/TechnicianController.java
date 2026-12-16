package com.smartlab.business.controller;

import com.smartlab.business.dto.ApiResponse;
import com.smartlab.business.dto.FaultMaintenanceDtos.TechnicianWorkloadDto;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.dto.UserProfileDtos.TechnicianDto;
import com.smartlab.business.dto.UserProfileDtos.TechnicianRequest;
import com.smartlab.business.security.SecurityUtils;
import com.smartlab.business.service.TechnicianService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/business/technicians")
public class TechnicianController {

    private final TechnicianService technicianService;

    public TechnicianController(TechnicianService technicianService) {
        this.technicianService = technicianService;
    }

    @GetMapping("/all")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<PagedResponse<TechnicianDto>>> list(
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Technicians fetched", technicianService.list(search, pageable)));
    }

    @GetMapping("/workload")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<TechnicianWorkloadDto>>> workload() {
        return ResponseEntity.ok(ApiResponse.ok("Technician workload fetched", technicianService.getWorkload()));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<TechnicianDto>> create(@Valid @RequestBody TechnicianRequest request) {
        TechnicianDto created = technicianService.create(request, SecurityUtils.currentUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Technician created", created));
    }
}
