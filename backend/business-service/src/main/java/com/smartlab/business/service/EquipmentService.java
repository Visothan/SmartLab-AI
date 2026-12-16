package com.smartlab.business.service;

import com.smartlab.business.dto.BookingDtos.BookingDto;
import com.smartlab.business.dto.EquipmentDtos.*;
import com.smartlab.business.dto.FaultMaintenanceDtos.FaultReportDto;
import com.smartlab.business.dto.FaultMaintenanceDtos.MaintenanceDto;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.entity.*;
import com.smartlab.business.entity.enums.EquipmentStatus;
import com.smartlab.business.exception.BusinessRuleException;
import com.smartlab.business.exception.DuplicateResourceException;
import com.smartlab.business.exception.ResourceNotFoundException;
import com.smartlab.business.repository.*;
import com.smartlab.business.security.SecurityUtils;
import com.smartlab.business.security.UserPrincipal;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class EquipmentService {

    private final EquipmentRepository equipmentRepository;
    private final LaboratoryRepository laboratoryRepository;
    private final BookingRepository bookingRepository;
    private final FaultReportRepository faultReportRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final AuditLogService auditLogService;

    public EquipmentService(
            EquipmentRepository equipmentRepository,
            LaboratoryRepository laboratoryRepository,
            BookingRepository bookingRepository,
            FaultReportRepository faultReportRepository,
            MaintenanceRecordRepository maintenanceRecordRepository,
            AuditLogService auditLogService) {
        this.equipmentRepository = equipmentRepository;
        this.laboratoryRepository = laboratoryRepository;
        this.bookingRepository = bookingRepository;
        this.faultReportRepository = faultReportRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<EquipmentDto> getStudentCatalog(
            UserPrincipal student, boolean onlyAvailable, Long labId, String category, String search, Pageable pageable) {
        if (student.departmentId() == null) {
            throw new IllegalStateException("Authenticated student lacks a department claim");
        }
        return PagedResponse.from(
                equipmentRepository.findStudentCatalog(student.departmentId(), onlyAvailable, labId, category, search, pageable),
                this::toDto
        );
    }

    @Transactional(readOnly = true)
    public PagedResponse<EquipmentDto> listByLaboratory(Long labId, UserPrincipal user, String search, Pageable pageable) {
        Laboratory lab = laboratoryRepository.findById(labId)
                .orElseThrow(() -> new ResourceNotFoundException("Laboratory not found: " + labId));
        SecurityUtils.assertSameDepartmentOrAdmin(
                user, lab.getDepartment().getId(), "Cannot view equipment in a laboratory outside your department");
        return PagedResponse.from(
                equipmentRepository.search(lab.getDepartment().getId(), labId, null, null, search, pageable),
                this::toDto
        );
    }

    @Transactional(readOnly = true)
    public PagedResponse<EquipmentDto> searchAll(
            UserPrincipal user, Long requestedDeptId, Long labId,
            EquipmentStatus status, String category, String search, Pageable pageable) {
        Long scopedDeptId = SecurityUtils.resolveScopedDepartment(user, requestedDeptId);
        return PagedResponse.from(equipmentRepository.search(scopedDeptId, labId, status, category, search, pageable), this::toDto);
    }

    @Transactional(readOnly = true)
    public EquipmentDto getById(Long id, UserPrincipal user) {
        Equipment eq = findEntity(id);
        SecurityUtils.assertSameDepartmentOrAdmin(
                user, eq.getLaboratory().getDepartment().getId(),
                "Equipment belongs to different department"
        );
        return toDto(eq);
    }

    @Transactional(readOnly = true)
    public PagedResponse<BookingDto> getBookingHistory(Long equipmentId, UserPrincipal user, Pageable pageable) {
        Equipment eq = findEntity(equipmentId);
        SecurityUtils.assertSameDepartmentOrAdmin(
                user, eq.getLaboratory().getDepartment().getId(), "Equipment belongs to different department");
        return PagedResponse.from(bookingRepository.findByEquipmentId(equipmentId, pageable), b -> new BookingDto(
                b.getId(), b.getStudent().getId(), b.getStudent().getName(), b.getStudent().getRegisterNumber(),
                b.getStudent().getEmail(), eq.getId(), eq.getName(), eq.getAssetCode(),
                eq.getLaboratory().getId(), eq.getLaboratory().getName(),
                eq.getLaboratory().getDepartment().getId(), eq.getLaboratory().getDepartment().getCode(),
                eq.getLaboratory().getDepartment().getName(), b.getBookingDate(), b.getStartTime(), b.getEndTime(),
                b.getStatus(), b.getPurpose(), b.isUrgent(), b.getFacultyRemarks(), b.getRejectionReason(),
                b.getReviewedByFaculty() != null ? b.getReviewedByFaculty().getName() : null,
                b.getQrPassCode(), b.getIssuedAt(), b.getCompletedAt(), b.getCreatedAt(), b.getUpdatedAt()
        ));
    }

    @Transactional(readOnly = true)
    public PagedResponse<FaultReportDto> getFaultHistory(Long equipmentId, UserPrincipal user, Pageable pageable) {
        Equipment eq = findEntity(equipmentId);
        SecurityUtils.assertSameDepartmentOrAdmin(
                user, eq.getLaboratory().getDepartment().getId(), "Equipment belongs to different department");
        return PagedResponse.from(faultReportRepository.findByEquipmentId(equipmentId, pageable), f -> new FaultReportDto(
                f.getId(), eq.getId(), eq.getName(), eq.getAssetCode(), eq.getLaboratory().getName(),
                eq.getLaboratory().getDepartment().getId(), eq.getLaboratory().getDepartment().getCode(),
                f.getReportedByUserId(), f.getReporterName(), f.getReporterRole(),
                f.getTitle(), f.getDescription(), f.getCategory(), f.getSeverity(), f.getReportedDate(),
                f.getImageUrl(), f.getStatus(), f.getResolutionNotes(),
                f.getResolvedAt(), f.getCreatedAt(), f.getUpdatedAt()
        ));
    }

    @Transactional(readOnly = true)
    public PagedResponse<MaintenanceDto> getMaintenanceHistory(Long equipmentId, UserPrincipal user, Pageable pageable) {
        Equipment eq = findEntity(equipmentId);
        SecurityUtils.assertSameDepartmentOrAdmin(
                user, eq.getLaboratory().getDepartment().getId(), "Equipment belongs to different department");
        return PagedResponse.from(maintenanceRecordRepository.findByEquipmentId(equipmentId, pageable), m -> new MaintenanceDto(
                m.getId(), eq.getId(), eq.getName(), eq.getAssetCode(), eq.getLaboratory().getName(),
                eq.getLaboratory().getDepartment().getId(), eq.getLaboratory().getDepartment().getCode(),
                m.getFaultReport() != null ? m.getFaultReport().getId() : null,
                m.getTechnician() != null ? m.getTechnician().getId() : null,
                m.getTechnician() != null ? m.getTechnician().getName() : null,
                m.getMaintenanceType(), m.getPriority(), m.getScheduledDate(),
                m.getDescription(), m.getMaintenanceNotes(), m.getRepairNotes(),
                m.getCompletionNotes(), m.getCompletionDate(), m.getStatus(),
                m.getCompletedAt(), m.getVerifiedByUserId(), m.getVerifiedAt(),
                m.getCreatedAt(), m.getUpdatedAt()
        ));
    }

    @Transactional
    public EquipmentDto create(EquipmentRequest request, UserPrincipal actor) {
        Laboratory lab = laboratoryRepository.findById(request.labId())
                .orElseThrow(() -> new ResourceNotFoundException("Laboratory not found: " + request.labId()));

        String assetCode = (request.assetCode() != null && !request.assetCode().isBlank())
                ? request.assetCode().trim().toUpperCase()
                : generateUniqueAssetCode(lab.getDepartment().getCode());

        if (equipmentRepository.existsByAssetCodeIgnoreCase(assetCode)) {
            throw new DuplicateResourceException("Equipment asset code already exists: " + assetCode);
        }
        if (request.serialNumber() != null && !request.serialNumber().isBlank()
                && equipmentRepository.existsBySerialNumberIgnoreCase(request.serialNumber().trim())) {
            throw new DuplicateResourceException("Equipment serial number already exists: " + request.serialNumber());
        }

        Equipment eq = new Equipment();
        eq.setLaboratory(lab);
        eq.setName(request.name().trim());
        eq.setAssetCode(assetCode);
        eq.setSerialNumber(request.serialNumber() != null && !request.serialNumber().isBlank()
                ? request.serialNumber().trim() : null);
        eq.setCategory(request.category().trim());
        eq.setManufacturer(request.manufacturer());
        eq.setModelNumber(request.modelNumber());
        eq.setLocation(request.location() != null && !request.location().isBlank()
                ? request.location().trim() : lab.getLocation());
        eq.setQuantity(request.quantity() != null ? request.quantity() : 1);
        eq.setImageUrl(request.imageUrl());
        eq.setDescription(request.description());
        eq.setPurchaseDate(request.purchaseDate());
        eq.setWarrantyDetails(request.warrantyDetails());
        eq.setWarrantyExpiryDate(request.warrantyExpiryDate());
        eq.setStatus(request.status() != null ? request.status() : EquipmentStatus.AVAILABLE);

        Equipment saved = equipmentRepository.save(eq);
        auditLogService.record(actor, "CREATE_EQUIPMENT", "EQUIPMENT", saved.getId(), "Created asset " + assetCode);
        return toDto(saved);
    }

    @Transactional
    public EquipmentDto update(Long id, EquipmentRequest request, UserPrincipal actor) {
        Equipment eq = findEntity(id);
        Laboratory lab = laboratoryRepository.findById(request.labId())
                .orElseThrow(() -> new ResourceNotFoundException("Laboratory not found: " + request.labId()));

        String assetCode = (request.assetCode() != null && !request.assetCode().isBlank())
                ? request.assetCode().trim().toUpperCase()
                : eq.getAssetCode();
        if (!eq.getAssetCode().equalsIgnoreCase(assetCode) && equipmentRepository.existsByAssetCodeIgnoreCase(assetCode)) {
            throw new DuplicateResourceException("Equipment asset code already exists: " + assetCode);
        }

        if (request.serialNumber() != null && !request.serialNumber().isBlank()
                && !request.serialNumber().trim().equalsIgnoreCase(eq.getSerialNumber())
                && equipmentRepository.existsBySerialNumberIgnoreCase(request.serialNumber().trim())) {
            throw new DuplicateResourceException("Equipment serial number already exists: " + request.serialNumber());
        }

        eq.setLaboratory(lab);
        eq.setName(request.name().trim());
        eq.setAssetCode(assetCode);
        eq.setSerialNumber(request.serialNumber() != null && !request.serialNumber().isBlank()
                ? request.serialNumber().trim() : null);
        eq.setCategory(request.category().trim());
        eq.setManufacturer(request.manufacturer());
        eq.setModelNumber(request.modelNumber());
        eq.setLocation(request.location() != null && !request.location().isBlank()
                ? request.location().trim() : lab.getLocation());
        if (request.quantity() != null) {
            eq.setQuantity(request.quantity());
        }
        eq.setImageUrl(request.imageUrl());
        eq.setDescription(request.description());
        eq.setPurchaseDate(request.purchaseDate());
        eq.setWarrantyDetails(request.warrantyDetails());
        eq.setWarrantyExpiryDate(request.warrantyExpiryDate());
        if (request.status() != null) {
            eq.setStatus(request.status());
        }

        Equipment saved = equipmentRepository.save(eq);
        auditLogService.record(actor, "UPDATE_EQUIPMENT", "EQUIPMENT", saved.getId(), "Updated asset " + assetCode);
        return toDto(saved);
    }

    @Transactional
    public EquipmentDto updateStatus(Long id, EquipmentStatus newStatus, UserPrincipal actor) {
        Equipment eq = findEntity(id);
        SecurityUtils.assertSameDepartmentOrAdmin(
                actor, eq.getLaboratory().getDepartment().getId(),
                "Cannot modify equipment outside your department"
        );
        eq.setStatus(newStatus);
        Equipment saved = equipmentRepository.save(eq);
        auditLogService.record(actor, "UPDATE_EQUIPMENT_STATUS", "EQUIPMENT", saved.getId(),
                "Status changed to " + newStatus);
        return toDto(saved);
    }

    @Transactional
    public void deleteSafely(Long id, UserPrincipal actor) {
        Equipment eq = findEntity(id);
        if (eq.getStatus() == EquipmentStatus.IN_USE) {
            throw new BusinessRuleException("Cannot delete equipment that is currently IN_USE");
        }
        if (bookingRepository.findByEquipmentId(id, Pageable.ofSize(1)).hasContent()
                || faultReportRepository.findByEquipmentId(id, Pageable.ofSize(1)).hasContent()) {
            throw new BusinessRuleException(
                    "Cannot delete equipment with existing booking or fault history. Mark it UNDER_MAINTENANCE instead.");
        }
        equipmentRepository.delete(eq);
        auditLogService.record(actor, "DELETE_EQUIPMENT", "EQUIPMENT", id, "Deleted equipment " + eq.getAssetCode());
    }

    public String generateUniqueAssetCode(String deptCode) {
        String prefix = "EQ-" + deptCode.toUpperCase() + "-";
        for (int i = 0; i < 10; i++) {
            String candidate = prefix + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            if (!equipmentRepository.existsByAssetCodeIgnoreCase(candidate)) {
                return candidate;
            }
        }
        return prefix + System.currentTimeMillis();
    }

    public Equipment findEntity(Long id) {
        return equipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment not found: " + id));
    }

    public EquipmentDto toDto(Equipment e) {
        return new EquipmentDto(
                e.getId(),
                e.getLaboratory().getId(),
                e.getLaboratory().getName(),
                e.getLaboratory().getLocation(),
                e.getLaboratory().getDepartment().getId(),
                e.getLaboratory().getDepartment().getCode(),
                e.getLaboratory().getDepartment().getName(),
                e.getName(),
                e.getAssetCode(),
                e.getSerialNumber(),
                e.getCategory(),
                e.getManufacturer(),
                e.getModelNumber(),
                e.getLocation() != null ? e.getLocation() : e.getLaboratory().getLocation(),
                e.getQuantity(),
                e.getImageUrl(),
                e.getDescription(),
                e.getPurchaseDate(),
                e.getWarrantyDetails(),
                e.getWarrantyExpiryDate(),
                e.getStatus(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }
}
