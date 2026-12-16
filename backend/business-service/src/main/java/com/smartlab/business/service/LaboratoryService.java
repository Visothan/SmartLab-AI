package com.smartlab.business.service;

import com.smartlab.business.dto.LaboratoryDtos.*;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.entity.Department;
import com.smartlab.business.entity.Laboratory;
import com.smartlab.business.entity.enums.RecordStatus;
import com.smartlab.business.exception.BusinessRuleException;
import com.smartlab.business.exception.DuplicateResourceException;
import com.smartlab.business.exception.ResourceNotFoundException;
import com.smartlab.business.repository.DepartmentRepository;
import com.smartlab.business.repository.EquipmentRepository;
import com.smartlab.business.repository.LaboratoryRepository;
import com.smartlab.business.security.SecurityUtils;
import com.smartlab.business.security.UserPrincipal;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LaboratoryService {

    private final LaboratoryRepository laboratoryRepository;
    private final DepartmentRepository departmentRepository;
    private final EquipmentRepository equipmentRepository;
    private final AuditLogService auditLogService;

    public LaboratoryService(
            LaboratoryRepository laboratoryRepository,
            DepartmentRepository departmentRepository,
            EquipmentRepository equipmentRepository,
            AuditLogService auditLogService) {
        this.laboratoryRepository = laboratoryRepository;
        this.departmentRepository = departmentRepository;
        this.equipmentRepository = equipmentRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<LaboratoryDto> listForUser(UserPrincipal user, Long requestedDeptId, String search, Pageable pageable) {
        Long scopedDeptId = SecurityUtils.resolveScopedDepartment(user, requestedDeptId);
        return PagedResponse.from(laboratoryRepository.search(scopedDeptId, search, pageable), this::toDto);
    }

    @Transactional(readOnly = true)
    public PagedResponse<LaboratoryDto> listPublic(String search, Pageable pageable) {
        return PagedResponse.from(laboratoryRepository.search(null, search, pageable), this::toDto);
    }

    @Transactional(readOnly = true)
    public LaboratoryDto getById(Long id, UserPrincipal user) {
        Laboratory lab = findEntity(id);
        SecurityUtils.assertSameDepartmentOrAdmin(
                user, lab.getDepartment().getId(), "Cannot view laboratory outside your department");
        return toDto(lab);
    }

    @Transactional
    public LaboratoryDto create(LaboratoryRequest request, UserPrincipal actor) {
        Department dept = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + request.departmentId()));
        String code = request.code().trim().toUpperCase();
        String name = request.name().trim();

        if (laboratoryRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Laboratory code already exists: " + code);
        }
        if (laboratoryRepository.existsByDepartmentIdAndNameIgnoreCase(dept.getId(), name)) {
            throw new DuplicateResourceException("Laboratory name already exists in department: " + name);
        }

        Laboratory lab = new Laboratory();
        lab.setDepartment(dept);
        lab.setName(name);
        lab.setCode(code);
        lab.setLocation(request.location().trim());
        lab.setCapacity(request.capacity());
        lab.setDescription(request.description());
        lab.setStatus(request.status() != null ? request.status() : RecordStatus.ACTIVE);

        Laboratory saved = laboratoryRepository.save(lab);
        auditLogService.record(actor, "CREATE_LAB", "LABORATORY", saved.getId(), "Created lab " + code);
        return toDto(saved);
    }

    @Transactional
    public LaboratoryDto update(Long id, LaboratoryRequest request, UserPrincipal actor) {
        Laboratory lab = findEntity(id);
        Department dept = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + request.departmentId()));

        String code = request.code().trim().toUpperCase();
        if (!lab.getCode().equalsIgnoreCase(code) && laboratoryRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Laboratory code already exists: " + code);
        }

        lab.setDepartment(dept);
        lab.setName(request.name().trim());
        lab.setCode(code);
        lab.setLocation(request.location().trim());
        lab.setCapacity(request.capacity());
        lab.setDescription(request.description());
        if (request.status() != null) {
            lab.setStatus(request.status());
        }

        Laboratory saved = laboratoryRepository.save(lab);
        auditLogService.record(actor, "UPDATE_LAB", "LABORATORY", saved.getId(), "Updated lab " + code);
        return toDto(saved);
    }

    @Transactional
    public LaboratoryDto assignDepartment(Long id, Long departmentId, UserPrincipal actor) {
        Laboratory lab = findEntity(id);
        Department dept = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + departmentId));
        lab.setDepartment(dept);
        Laboratory saved = laboratoryRepository.save(lab);
        auditLogService.record(actor, "ASSIGN_LAB_DEPARTMENT", "LABORATORY", saved.getId(),
                "Assigned to department " + dept.getCode());
        return toDto(saved);
    }

    @Transactional
    public LaboratoryDto toggleStatus(Long id, UserPrincipal actor) {
        Laboratory lab = findEntity(id);
        lab.setStatus(lab.getStatus() == RecordStatus.ACTIVE ? RecordStatus.INACTIVE : RecordStatus.ACTIVE);
        Laboratory saved = laboratoryRepository.save(lab);
        auditLogService.record(actor, "TOGGLE_LAB_STATUS", "LABORATORY", saved.getId(), "Status -> " + saved.getStatus());
        return toDto(saved);
    }

    @Transactional
    public void deleteSafely(Long id, UserPrincipal actor) {
        Laboratory lab = findEntity(id);
        if (equipmentRepository.countByLaboratoryId(id) > 0) {
            throw new BusinessRuleException("Cannot delete laboratory that still houses equipment. Deactivate it instead.");
        }
        laboratoryRepository.delete(lab);
        auditLogService.record(actor, "DELETE_LAB", "LABORATORY", id, "Deleted empty lab " + lab.getCode());
    }

    public Laboratory findEntity(Long id) {
        return laboratoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Laboratory not found: " + id));
    }

    public LaboratoryDto toDto(Laboratory l) {
        return new LaboratoryDto(
                l.getId(),
                l.getDepartment().getId(),
                l.getDepartment().getCode(),
                l.getDepartment().getName(),
                l.getName(),
                l.getCode(),
                l.getLocation(),
                l.getCapacity(),
                l.getDescription(),
                l.getStatus(),
                l.getCreatedAt(),
                l.getUpdatedAt()
        );
    }
}
