package com.smartlab.business.service;

import com.smartlab.business.dto.DepartmentDtos.*;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.entity.Department;
import com.smartlab.business.entity.enums.*;
import com.smartlab.business.exception.BusinessRuleException;
import com.smartlab.business.exception.DuplicateResourceException;
import com.smartlab.business.exception.ResourceNotFoundException;
import com.smartlab.business.repository.*;
import com.smartlab.business.security.UserPrincipal;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final LaboratoryRepository laboratoryRepository;
    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;
    private final EquipmentRepository equipmentRepository;
    private final BookingRepository bookingRepository;
    private final FaultReportRepository faultReportRepository;
    private final AuditLogService auditLogService;

    public DepartmentService(
            DepartmentRepository departmentRepository,
            LaboratoryRepository laboratoryRepository,
            FacultyRepository facultyRepository,
            StudentRepository studentRepository,
            EquipmentRepository equipmentRepository,
            BookingRepository bookingRepository,
            FaultReportRepository faultReportRepository,
            AuditLogService auditLogService) {
        this.departmentRepository = departmentRepository;
        this.laboratoryRepository = laboratoryRepository;
        this.facultyRepository = facultyRepository;
        this.studentRepository = studentRepository;
        this.equipmentRepository = equipmentRepository;
        this.bookingRepository = bookingRepository;
        this.faultReportRepository = faultReportRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<DepartmentDto> list(String search, Pageable pageable) {
        return PagedResponse.from(departmentRepository.search(search, pageable), this::toDto);
    }

    @Transactional(readOnly = true)
    public DepartmentDto getById(Long id) {
        return toDto(findEntity(id));
    }

    @Transactional(readOnly = true)
    public DepartmentStatsDto getStats(Long id) {
        Department d = findEntity(id);
        long totalLabs = laboratoryRepository.countByDepartmentId(id);
        long activeLabs = laboratoryRepository.countByDepartmentIdAndStatus(id, RecordStatus.ACTIVE);
        long totalStudents = studentRepository.countByDepartmentId(id);
        long totalFaculty = facultyRepository.countByDepartmentId(id);
        long totalEquip = equipmentRepository.countByDepartmentId(id);
        long availableEquip = equipmentRepository.countByDepartmentIdAndStatus(id, EquipmentStatus.AVAILABLE);
        long faultyEquip = equipmentRepository.countByDepartmentIdAndStatus(id, EquipmentStatus.FAULTY);
        long maintEquip = equipmentRepository.countByDepartmentIdAndStatus(id, EquipmentStatus.UNDER_MAINTENANCE);
        long activeBookings = bookingRepository.countByDepartmentIdAndStatusIn(
                id, List.of(BookingStatus.PENDING, BookingStatus.APPROVED, BookingStatus.IN_USE));
        long openFaults = faultReportRepository.countByDepartmentIdAndStatusIn(
                id, List.of(FaultStatus.REPORTED, FaultStatus.IN_PROGRESS));

        return new DepartmentStatsDto(
                d.getId(), d.getCode(), d.getName(),
                totalLabs, activeLabs, totalStudents, totalFaculty,
                totalEquip, availableEquip, faultyEquip, maintEquip,
                activeBookings, openFaults
        );
    }

    @Transactional
    public DepartmentDto create(DepartmentRequest request, UserPrincipal actor) {
        String code = request.code().trim().toUpperCase();
        String name = request.name().trim();
        if (departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Department code already exists: " + code);
        }
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Department name already exists: " + name);
        }

        Department d = new Department();
        d.setName(name);
        d.setCode(code);
        d.setHodName(request.hodName());
        d.setDescription(request.description());
        d.setStatus(request.status() != null ? request.status() : RecordStatus.ACTIVE);

        Department saved = departmentRepository.save(d);
        auditLogService.record(actor, "CREATE_DEPARTMENT", "DEPARTMENT", saved.getId(), "Created department " + code);
        return toDto(saved);
    }

    @Transactional
    public DepartmentDto update(Long id, DepartmentRequest request, UserPrincipal actor) {
        Department d = findEntity(id);
        String code = request.code().trim().toUpperCase();
        String name = request.name().trim();

        if (!d.getCode().equalsIgnoreCase(code) && departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Department code already exists: " + code);
        }
        if (!d.getName().equalsIgnoreCase(name) && departmentRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Department name already exists: " + name);
        }

        d.setName(name);
        d.setCode(code);
        d.setHodName(request.hodName());
        d.setDescription(request.description());
        if (request.status() != null) {
            d.setStatus(request.status());
        }

        Department saved = departmentRepository.save(d);
        auditLogService.record(actor, "UPDATE_DEPARTMENT", "DEPARTMENT", saved.getId(), "Updated department " + code);
        return toDto(saved);
    }

    @Transactional
    public DepartmentDto updateHod(Long id, String hodName, UserPrincipal actor) {
        Department d = findEntity(id);
        d.setHodName(hodName.trim());
        Department saved = departmentRepository.save(d);
        auditLogService.record(actor, "ASSIGN_HOD", "DEPARTMENT", saved.getId(), "Assigned HOD: " + hodName);
        return toDto(saved);
    }

    @Transactional
    public DepartmentDto toggleStatus(Long id, UserPrincipal actor) {
        Department d = findEntity(id);
        d.setStatus(d.getStatus() == RecordStatus.ACTIVE ? RecordStatus.INACTIVE : RecordStatus.ACTIVE);
        Department saved = departmentRepository.save(d);
        auditLogService.record(actor, "TOGGLE_DEPARTMENT_STATUS", "DEPARTMENT", saved.getId(), "Status -> " + saved.getStatus());
        return toDto(saved);
    }

    @Transactional
    public void deleteSafely(Long id, UserPrincipal actor) {
        Department d = findEntity(id);
        long labs = laboratoryRepository.countByDepartmentId(id);
        long students = studentRepository.countByDepartmentId(id);
        long faculty = facultyRepository.countByDepartmentId(id);
        if (labs > 0 || students > 0 || faculty > 0) {
            throw new BusinessRuleException(
                    "Cannot delete department with linked laboratories, students, or faculty. Deactivate it instead.");
        }
        departmentRepository.delete(d);
        auditLogService.record(actor, "DELETE_DEPARTMENT", "DEPARTMENT", id, "Deleted empty department " + d.getCode());
    }

    public Department findEntity(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + id));
    }

    private DepartmentDto toDto(Department d) {
        long labs = laboratoryRepository.countByDepartmentId(d.getId());
        long facultyCount = facultyRepository.countByDepartmentId(d.getId());
        long studentCount = studentRepository.countByDepartmentId(d.getId());
        long equipmentCount = equipmentRepository.countByDepartmentId(d.getId());
        return new DepartmentDto(
                d.getId(), d.getName(), d.getCode(), d.getHodName(), d.getDescription(),
                d.getStatus(), labs, facultyCount, studentCount, equipmentCount,
                d.getCreatedAt(), d.getUpdatedAt()
        );
    }
}
