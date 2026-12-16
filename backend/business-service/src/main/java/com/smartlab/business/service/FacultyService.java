package com.smartlab.business.service;

import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.dto.UserProfileDtos.FacultyDto;
import com.smartlab.business.dto.UserProfileDtos.FacultyRequest;
import com.smartlab.business.entity.Department;
import com.smartlab.business.entity.Faculty;
import com.smartlab.business.entity.Laboratory;
import com.smartlab.business.entity.enums.RecordStatus;
import com.smartlab.business.exception.BusinessRuleException;
import com.smartlab.business.exception.DuplicateResourceException;
import com.smartlab.business.exception.ResourceNotFoundException;
import com.smartlab.business.repository.DepartmentRepository;
import com.smartlab.business.repository.FacultyRepository;
import com.smartlab.business.repository.LaboratoryRepository;
import com.smartlab.business.security.UserPrincipal;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FacultyService {

    private final FacultyRepository facultyRepository;
    private final DepartmentRepository departmentRepository;
    private final LaboratoryRepository laboratoryRepository;
    private final AuditLogService auditLogService;

    public FacultyService(
            FacultyRepository facultyRepository,
            DepartmentRepository departmentRepository,
            LaboratoryRepository laboratoryRepository,
            AuditLogService auditLogService) {
        this.facultyRepository = facultyRepository;
        this.departmentRepository = departmentRepository;
        this.laboratoryRepository = laboratoryRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<FacultyDto> search(Long departmentId, String designation, String search, Pageable pageable) {
        return PagedResponse.from(facultyRepository.search(departmentId, designation, search, pageable), this::toDto);
    }

    @Transactional
    public FacultyDto create(FacultyRequest request, UserPrincipal actor) {
        String email = request.email().trim().toLowerCase();
        String empCode = request.employeeCode().trim().toUpperCase();

        if (facultyRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Faculty email already exists: " + email);
        }
        if (facultyRepository.existsByEmployeeCodeIgnoreCase(empCode)) {
            throw new DuplicateResourceException("Employee code already exists: " + empCode);
        }

        Department dept = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + request.departmentId()));

        Laboratory lab = null;
        if (request.assignedLabId() != null) {
            lab = laboratoryRepository.findById(request.assignedLabId())
                    .orElseThrow(() -> new ResourceNotFoundException("Laboratory not found: " + request.assignedLabId()));
            if (!lab.getDepartment().getId().equals(dept.getId())) {
                throw new BusinessRuleException("Assigned laboratory must belong to the faculty member's department");
            }
        }

        Faculty f = new Faculty();
        f.setUserId(request.userId());
        f.setDepartment(dept);
        f.setAssignedLab(lab);
        f.setName(request.name().trim());
        f.setEmail(email);
        f.setEmployeeCode(empCode);
        f.setDesignation(request.designation().trim());
        f.setPhone(request.phone());
        f.setStatus(request.status() != null ? request.status() : RecordStatus.ACTIVE);

        Faculty saved = facultyRepository.save(f);
        auditLogService.record(actor, "CREATE_FACULTY", "FACULTY", saved.getId(), "Created faculty " + empCode);
        return toDto(saved);
    }

    @Transactional
    public FacultyDto assignLaboratory(Long facultyId, Long labId, UserPrincipal actor) {
        Faculty f = facultyRepository.findById(facultyId)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found: " + facultyId));
        Laboratory lab = laboratoryRepository.findById(labId)
                .orElseThrow(() -> new ResourceNotFoundException("Laboratory not found: " + labId));

        if (!lab.getDepartment().getId().equals(f.getDepartment().getId())) {
            throw new BusinessRuleException("Laboratory belongs to a different department");
        }

        f.setAssignedLab(lab);
        Faculty saved = facultyRepository.save(f);
        auditLogService.record(actor, "ASSIGN_LAB_TO_FACULTY", "FACULTY", saved.getId(), "Assigned lab " + lab.getCode());
        return toDto(saved);
    }

    public Faculty findByPrincipal(UserPrincipal user) {
        if (user.userId() != null) {
            var byUser = facultyRepository.findByUserId(user.userId());
            if (byUser.isPresent()) {
                return byUser.get();
            }
        }
        return facultyRepository.findByEmailIgnoreCase(user.email())
                .orElse(null);
    }

    public FacultyDto toDto(Faculty f) {
        return new FacultyDto(
                f.getId(),
                f.getUserId(),
                f.getDepartment().getId(),
                f.getDepartment().getCode(),
                f.getDepartment().getName(),
                f.getAssignedLab() != null ? f.getAssignedLab().getId() : null,
                f.getAssignedLab() != null ? f.getAssignedLab().getName() : null,
                f.getName(),
                f.getEmail(),
                f.getEmployeeCode(),
                f.getDesignation(),
                f.getPhone(),
                f.getStatus(),
                f.getCreatedAt(),
                f.getUpdatedAt()
        );
    }
}
