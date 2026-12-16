package com.smartlab.business.controller;

import com.smartlab.business.dto.ApiResponse;
import com.smartlab.business.dto.CsvDtos.CsvImportResultDto;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.dto.UserProfileDtos.FacultyDto;
import com.smartlab.business.dto.UserProfileDtos.FacultyRequest;
import com.smartlab.business.security.SecurityUtils;
import com.smartlab.business.service.CsvImportExportService;
import com.smartlab.business.service.FacultyService;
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

import java.util.Map;

@RestController
@RequestMapping("/api/business/faculty")
public class FacultyController {

    private final FacultyService facultyService;
    private final CsvImportExportService csvService;

    public FacultyController(FacultyService facultyService, CsvImportExportService csvService) {
        this.facultyService = facultyService;
        this.csvService = csvService;
    }

    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PagedResponse<FacultyDto>>> listAll(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String designation,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Faculty fetched",
                facultyService.search(departmentId, designation, search, pageable)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<FacultyDto>> create(@Valid @RequestBody FacultyRequest request) {
        FacultyDto created = facultyService.create(request, SecurityUtils.currentUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Faculty created", created));
    }

    @PostMapping("/{id}/laboratories")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<FacultyDto>> assignLab(
            @PathVariable Long id,
            @RequestBody Map<String, Long> body) {
        Long labId = body.get("labId");
        return ResponseEntity.ok(ApiResponse.ok("Laboratory assigned to faculty",
                facultyService.assignLaboratory(id, labId, SecurityUtils.currentUser())));
    }

    @PostMapping(value = "/import-csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CsvImportResultDto>> importCsv(@RequestParam("file") MultipartFile file) {
        CsvImportResultDto result = csvService.importFaculty(file, SecurityUtils.currentUser());
        return ResponseEntity.ok(ApiResponse.ok("Faculty CSV import processed", result));
    }

    @GetMapping(value = "/export-csv", produces = "text/csv")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> exportCsv(@RequestParam(required = false) Long departmentId) {
        String csv = csvService.exportFacultyCsv(departmentId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=faculty.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}
