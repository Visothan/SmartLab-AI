package com.smartlab.business.service;

import com.smartlab.business.dto.FaultMaintenanceDtos.TechnicianWorkloadDto;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.dto.UserProfileDtos.TechnicianDto;
import com.smartlab.business.dto.UserProfileDtos.TechnicianRequest;
import com.smartlab.business.entity.Department;
import com.smartlab.business.entity.Technician;
import com.smartlab.business.entity.enums.MaintenanceStatus;
import com.smartlab.business.entity.enums.RecordStatus;
import com.smartlab.business.exception.DuplicateResourceException;
import com.smartlab.business.exception.ResourceNotFoundException;
import com.smartlab.business.repository.DepartmentRepository;
import com.smartlab.business.repository.MaintenanceRecordRepository;
import com.smartlab.business.repository.TechnicianRepository;
import com.smartlab.business.security.UserPrincipal;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TechnicianService {

    private final TechnicianRepository technicianRepository;
    private final DepartmentRepository departmentRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final AuditLogService auditLogService;

    public TechnicianService(
            TechnicianRepository technicianRepository,
            DepartmentRepository departmentRepository,
            MaintenanceRecordRepository maintenanceRecordRepository,
            AuditLogService auditLogService) {
        this.technicianRepository = technicianRepository;
        this.departmentRepository = departmentRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<TechnicianDto> list(String search, Pageable pageable) {
        return PagedResponse.from(technicianRepository.search(search, pageable), this::toDto);
    }

    @Transactional(readOnly = true)
    public List<TechnicianWorkloadDto> getWorkload() {
        return technicianRepository.findAll().stream().map(t -> {
            long scheduled = maintenanceRecordRepository.countByTechnicianIdAndStatus(t.getId(), MaintenanceStatus.SCHEDULED);
            long inProgress = maintenanceRecordRepository.countByTechnicianIdAndStatus(t.getId(), MaintenanceStatus.IN_PROGRESS);
            long pendingVerif = maintenanceRecordRepository.countByTechnicianIdAndStatus(t.getId(), MaintenanceStatus.PENDING_VERIFICATION);
            long completed = maintenanceRecordRepository.countByTechnicianIdAndStatus(t.getId(), MaintenanceStatus.COMPLETED);
            return new TechnicianWorkloadDto(
                    t.getId(), t.getName(), t.getEmployeeCode(), t.getSpecialization(),
                    scheduled, inProgress, pendingVerif, completed,
                    scheduled + inProgress + pendingVerif
            );
        }).toList();
    }

    @Transactional
    public TechnicianDto create(TechnicianRequest request, UserPrincipal actor) {
        String email = request.email().trim().toLowerCase();
        String empCode = request.employeeCode().trim().toUpperCase();

        if (technicianRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Technician email already exists: " + email);
        }
        if (technicianRepository.existsByEmployeeCodeIgnoreCase(empCode)) {
            throw new DuplicateResourceException("Technician employee code already exists: " + empCode);
        }

        Department dept = null;
        if (request.departmentId() != null) {
            dept = departmentRepository.findById(request.departmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + request.departmentId()));
        }

        Technician t = new Technician();
        t.setDepartment(dept);
        t.setName(request.name().trim());
        t.setEmail(email);
        t.setEmployeeCode(empCode);
        t.setSpecialization(request.specialization().trim());
        t.setPhone(request.phone());
        t.setStatus(request.status() != null ? request.status() : RecordStatus.ACTIVE);

        Technician saved = technicianRepository.save(t);
        auditLogService.record(actor, "CREATE_TECHNICIAN", "TECHNICIAN", saved.getId(), "Created technician " + empCode);
        return toDto(saved);
    }

    public Technician findEntity(Long id) {
        return technicianRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Technician not found: " + id));
    }

    public TechnicianDto toDto(Technician t) {
        return new TechnicianDto(
                t.getId(),
                t.getDepartment() != null ? t.getDepartment().getId() : null,
                t.getDepartment() != null ? t.getDepartment().getCode() : null,
                t.getName(),
                t.getEmail(),
                t.getEmployeeCode(),
                t.getSpecialization(),
                t.getPhone(),
                t.getStatus(),
                t.getCreatedAt(),
                t.getUpdatedAt()
        );
    }
}
