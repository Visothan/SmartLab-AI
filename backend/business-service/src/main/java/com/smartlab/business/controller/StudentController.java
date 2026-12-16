package com.smartlab.business.controller;

import com.smartlab.business.dto.ApiResponse;
import com.smartlab.business.dto.CsvDtos.CsvImportResultDto;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.dto.UserProfileDtos.StudentDto;
import com.smartlab.business.dto.UserProfileDtos.StudentRequest;
import com.smartlab.business.security.SecurityUtils;
import com.smartlab.business.service.CsvImportExportService;
import com.smartlab.business.service.StudentService;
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
@RequestMapping("/api/business/students")
public class StudentController {

    private final StudentService studentService;
    private final CsvImportExportService csvService;

    public StudentController(StudentService studentService, CsvImportExportService csvService) {
        this.studentService = studentService;
        this.csvService = csvService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<StudentDto>> myProfile() {
        return ResponseEntity.ok(ApiResponse.ok("Student profile fetched",
                studentService.getMyProfile(SecurityUtils.currentUser())));
    }

    @PatchMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<StudentDto>> updateMyProfile(@RequestBody java.util.Map<String, String> body) {
        return ResponseEntity.ok(ApiResponse.ok("Student profile updated",
                studentService.updateMyProfile(SecurityUtils.currentUser(), body.get("phone"), body.get("section"))));
    }

    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PagedResponse<StudentDto>>> listAll(
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Students fetched", studentService.search(null, search, pageable)));
    }

    @GetMapping("/department/{code}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PagedResponse<StudentDto>>> listByDepartment(
            @PathVariable String code,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Department students fetched",
                studentService.search(code, search, pageable)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<StudentDto>> create(@Valid @RequestBody StudentRequest request) {
        StudentDto created = studentService.create(request, SecurityUtils.currentUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Student created", created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<StudentDto>> update(
            @PathVariable Long id,
            @Valid @RequestBody StudentRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Student updated",
                studentService.update(id, request, SecurityUtils.currentUser())));
    }

    @PatchMapping("/{id}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<StudentDto>> toggleActivation(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Student status toggled",
                studentService.toggleStatus(id, SecurityUtils.currentUser())));
    }

    @PostMapping(value = "/import-csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CsvImportResultDto>> importCsv(@RequestParam("file") MultipartFile file) {
        CsvImportResultDto result = csvService.importStudents(file, SecurityUtils.currentUser());
        return ResponseEntity.ok(ApiResponse.ok("Student CSV import processed", result));
    }

    @GetMapping(value = "/export-csv", produces = "text/csv")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> exportCsv(@RequestParam(required = false) String departmentCode) {
        String csv = csvService.exportStudentsCsv(departmentCode);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=students.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}
