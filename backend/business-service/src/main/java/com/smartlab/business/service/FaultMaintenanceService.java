package com.smartlab.business.service;

import com.smartlab.business.config.FaultTriageProperties;
import com.smartlab.business.dto.FaultMaintenanceDtos.*;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.entity.*;
import com.smartlab.business.entity.enums.*;
import com.smartlab.business.exception.BusinessRuleException;
import com.smartlab.business.exception.ResourceNotFoundException;
import com.smartlab.business.repository.*;
import com.smartlab.business.security.SecurityUtils;
import com.smartlab.business.security.UserPrincipal;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class FaultMaintenanceService {

    private static final Long DEFAULT_ADMIN_USER_ID = 1L;

    private final FaultReportRepository faultReportRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final EquipmentRepository equipmentRepository;
    private final TechnicianRepository technicianRepository;
    private final FacultyRepository facultyRepository;
    private final NotificationService notificationService;
    private final EmailDispatchService emailDispatchService;
    private final TwilioSmsSimulatorService smsSimulatorService;
    private final AuditLogService auditLogService;
    private final FaultTriageProperties faultTriageProperties;

    public FaultMaintenanceService(
            FaultReportRepository faultReportRepository,
            MaintenanceRecordRepository maintenanceRecordRepository,
            EquipmentRepository equipmentRepository,
            TechnicianRepository technicianRepository,
            FacultyRepository facultyRepository,
            NotificationService notificationService,
            EmailDispatchService emailDispatchService,
            TwilioSmsSimulatorService smsSimulatorService,
            AuditLogService auditLogService,
            FaultTriageProperties faultTriageProperties) {
        this.faultReportRepository = faultReportRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.equipmentRepository = equipmentRepository;
        this.technicianRepository = technicianRepository;
        this.facultyRepository = facultyRepository;
        this.notificationService = notificationService;
        this.emailDispatchService = emailDispatchService;
        this.smsSimulatorService = smsSimulatorService;
        this.auditLogService = auditLogService;
        this.faultTriageProperties = faultTriageProperties;
    }

    @Transactional
    public FaultReportDto reportFault(CreateFaultRequest request, UserPrincipal principal) {
        Equipment equipment = equipmentRepository.findById(request.equipmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Equipment not found: " + request.equipmentId()));

        Long deptId = equipment.getLaboratory().getDepartment().getId();
        SecurityUtils.assertSameDepartmentOrAdmin(
                principal, deptId, "Cannot report fault for equipment outside your department"
        );

        FaultSeverity severity = request.severity() != null
                ? request.severity()
                : triageSeverity(request.title() + " " + request.description());

        FaultReport report = new FaultReport();
        report.setEquipment(equipment);
        report.setReportedByUserId(principal.userId());
        report.setReporterName(principal.name());
        report.setReporterRole(principal.role());
        report.setTitle(request.title().trim());
        report.setDescription(request.description().trim());
        report.setCategory(request.category().trim());
        report.setSeverity(severity);
        report.setReportedDate(request.reportedDate() != null ? request.reportedDate() : LocalDate.now());
        report.setImageUrl(request.imageUrl() != null && !request.imageUrl().isBlank() ? request.imageUrl().trim() : null);
        report.setStatus(FaultStatus.REPORTED);

        equipment.setStatus(EquipmentStatus.FAULTY);
        equipmentRepository.save(equipment);

        FaultReport saved = faultReportRepository.save(report);

        // Notify Administrator
        notificationService.notifyUser(
                DEFAULT_ADMIN_USER_ID,
                severity + " Fault: " + saved.getTitle(),
                equipment.getName() + " (" + equipment.getAssetCode() + ") marked FAULTY by " + principal.name(),
                NotificationType.FAULT,
                saved.getId()
        );

        // Notify Department Faculty
        for (Faculty fac : facultyRepository.findByDepartmentId(deptId)) {
            notificationService.notifyUser(
                    fac.getUserId(),
                    severity + " Equipment Fault Reported",
                    equipment.getName() + " marked FAULTY: " + saved.getTitle(),
                    NotificationType.FAULT,
                    saved.getId()
            );
            if (severity == FaultSeverity.CRITICAL || severity == FaultSeverity.HIGH) {
                emailDispatchService.sendHtmlEmail(
                        fac.getEmail(),
                        "SmartLab AI Alert [" + severity + "] - " + equipment.getName(),
                        EmailTemplateBuilder.faultAlert(fac.getName(), saved)
                );
            }
        }

        // Notify Technicians with user accounts
        technicianRepository.findAll().stream()
                .filter(t -> t.getUserId() != null
                        && (t.getDepartment() == null || t.getDepartment().getId().equals(deptId)))
                .forEach(t -> notificationService.notifyUser(
                        t.getUserId(),
                        "New Fault Alert (" + severity + ")",
                        equipment.getName() + ": " + saved.getTitle(),
                        NotificationType.FAULT,
                        saved.getId()
                ));

        auditLogService.record(principal, "REPORT_FAULT", "FAULT_REPORT", saved.getId(),
                "Equipment " + equipment.getAssetCode() + " marked FAULTY (" + severity + ")");
        return toFaultDto(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<FaultReportDto> searchFaults(
            UserPrincipal principal, Long requestedDeptId, boolean myReportsOnly,
            FaultStatus status, FaultSeverity severity, String category, String search, Pageable pageable) {
        Long deptId = SecurityUtils.resolveScopedDepartment(principal, requestedDeptId);
        Long reporterId = ("STUDENT".equalsIgnoreCase(principal.role()) || myReportsOnly) ? principal.userId() : null;
        return PagedResponse.from(
                faultReportRepository.search(deptId, reporterId, status, severity, category, search, pageable),
                this::toFaultDto
        );
    }

    @Transactional
    public MaintenanceDto assignTechnician(Long faultId, AssignFaultRequest request, UserPrincipal principal) {
        FaultReport fault = faultReportRepository.findById(faultId)
                .orElseThrow(() -> new ResourceNotFoundException("Fault report not found: " + faultId));

        Long deptId = fault.getEquipment().getLaboratory().getDepartment().getId();
        SecurityUtils.assertSameDepartmentOrAdmin(
                principal, deptId, "Cannot manage faults outside your department"
        );

        if (fault.getStatus() == FaultStatus.RESOLVED) {
            throw new BusinessRuleException("Fault report is already resolved");
        }

        Technician tech = technicianRepository.findById(request.technicianId())
                .orElseThrow(() -> new ResourceNotFoundException("Technician not found: " + request.technicianId()));

        fault.setStatus(FaultStatus.IN_PROGRESS);
        faultReportRepository.save(fault);

        Equipment equipment = fault.getEquipment();
        equipment.setStatus(EquipmentStatus.UNDER_MAINTENANCE);
        equipmentRepository.save(equipment);

        LocalDate scheduledDate = request.scheduledDate() != null ? request.scheduledDate() : LocalDate.now();
        MaintenanceRecord record = new MaintenanceRecord();
        record.setEquipment(equipment);
        record.setFaultReport(fault);
        record.setTechnician(tech);
        record.setMaintenanceType(MaintenanceType.CORRECTIVE);
        record.setPriority(request.priority() != null ? request.priority() : fault.getSeverity());
        record.setScheduledDate(scheduledDate);
        record.setDescription("Fault #" + fault.getId() + " - " + fault.getTitle() + ": " + fault.getDescription());
        record.setMaintenanceNotes(request.maintenanceNotes() != null ? request.maintenanceNotes().trim() : null);
        record.setStatus(scheduledDate.isAfter(LocalDate.now()) ? MaintenanceStatus.SCHEDULED : MaintenanceStatus.IN_PROGRESS);

        MaintenanceRecord saved = maintenanceRecordRepository.save(record);

        if (tech.getUserId() != null) {
            notificationService.notifyUser(
                    tech.getUserId(),
                    "Maintenance Task Assigned (" + saved.getPriority() + ")",
                    "Assigned to repair " + equipment.getName() + " (" + equipment.getAssetCode() + ") on " + scheduledDate,
                    NotificationType.MAINTENANCE,
                    saved.getId()
            );
        }

        emailDispatchService.sendHtmlEmail(
                tech.getEmail(),
                "SmartLab AI Maintenance Assignment [" + saved.getPriority() + "] - " + equipment.getName(),
                EmailTemplateBuilder.technicianAssignment(tech.getName(), saved)
        );
        smsSimulatorService.sendSms(tech.getPhone(),
                "SmartLab AI: Assigned maintenance #" + saved.getId() + " for " + equipment.getAssetCode());

        auditLogService.record(principal, "ASSIGN_TECHNICIAN", "MAINTENANCE", saved.getId(),
                "Assigned " + tech.getName() + " to fault #" + fault.getId());
        return toMaintenanceDto(saved);
    }

    @Transactional
    public MaintenanceDto scheduleMaintenance(ScheduleMaintenanceRequest request, UserPrincipal principal) {
        Equipment equipment = equipmentRepository.findById(request.equipmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Equipment not found: " + request.equipmentId()));

        SecurityUtils.assertSameDepartmentOrAdmin(
                principal, equipment.getLaboratory().getDepartment().getId(),
                "Cannot schedule maintenance outside your department"
        );

        Technician tech = null;
        if (request.technicianId() != null) {
            tech = technicianRepository.findById(request.technicianId())
                    .orElseThrow(() -> new ResourceNotFoundException("Technician not found: " + request.technicianId()));
        }

        MaintenanceRecord record = new MaintenanceRecord();
        record.setEquipment(equipment);
        record.setTechnician(tech);
        record.setMaintenanceType(request.maintenanceType());
        record.setPriority(request.priority() != null ? request.priority() : FaultSeverity.MEDIUM);
        record.setScheduledDate(request.scheduledDate());
        record.setDescription(request.description().trim());
        record.setMaintenanceNotes(request.maintenanceNotes() != null ? request.maintenanceNotes().trim() : null);
        record.setStatus(MaintenanceStatus.SCHEDULED);

        if (!request.scheduledDate().isAfter(LocalDate.now())) {
            equipment.setStatus(EquipmentStatus.UNDER_MAINTENANCE);
            equipmentRepository.save(equipment);
        }

        MaintenanceRecord saved = maintenanceRecordRepository.save(record);
        if (tech != null && tech.getUserId() != null) {
            notificationService.notifyUser(
                    tech.getUserId(),
                    "Preventive Maintenance Scheduled",
                    equipment.getName() + " scheduled for " + request.maintenanceType() + " on " + request.scheduledDate(),
                    NotificationType.MAINTENANCE,
                    saved.getId()
            );
        }

        auditLogService.record(principal, "SCHEDULE_MAINTENANCE", "MAINTENANCE", saved.getId(),
                "Scheduled " + request.maintenanceType() + " for " + equipment.getAssetCode());
        return toMaintenanceDto(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<MaintenanceDto> getMyTechnicianTasks(
            UserPrincipal principal, Long requestedTechnicianId, MaintenanceStatus status, String search, Pageable pageable) {
        Long techId;
        if (SecurityUtils.isAdmin(principal)) {
            techId = requestedTechnicianId;
        } else {
            Technician tech = findTechnicianByPrincipal(principal);
            if (requestedTechnicianId != null && !requestedTechnicianId.equals(tech.getId())) {
                throw new AccessDeniedException("Cannot view another technician's tasks");
            }
            techId = tech.getId();
        }
        return PagedResponse.from(
                maintenanceRecordRepository.search(null, techId, status, search, pageable),
                this::toMaintenanceDto
        );
    }

    @Transactional
    public MaintenanceDto updateStatus(Long maintenanceId, UpdateMaintenanceStatusRequest request, UserPrincipal principal) {
        MaintenanceRecord record = findMaintenance(maintenanceId);
        validateTransition(record.getStatus(), request.status());

        if (request.status() == MaintenanceStatus.COMPLETED) {
            throw new BusinessRuleException("Use /verify or /complete endpoint to authorize final completion and restore equipment");
        }

        record.setStatus(request.status());
        if (request.notes() != null && !request.notes().isBlank()) {
            record.setMaintenanceNotes(request.notes().trim());
        }
        if (request.status() == MaintenanceStatus.IN_PROGRESS) {
            Equipment eq = record.getEquipment();
            eq.setStatus(EquipmentStatus.UNDER_MAINTENANCE);
            equipmentRepository.save(eq);
        }

        MaintenanceRecord saved = maintenanceRecordRepository.save(record);
        auditLogService.record(principal, "UPDATE_MAINTENANCE_STATUS", "MAINTENANCE", saved.getId(),
                "Status transitioned to " + request.status());
        return toMaintenanceDto(saved);
    }

    @Transactional
    public MaintenanceDto updateRepairProgress(Long maintenanceId, TechnicianProgressRequest request, UserPrincipal principal) {
        MaintenanceRecord record = findMaintenance(maintenanceId);
        assertAssignedTechnicianOrAdmin(record, principal);

        if (record.getStatus() == MaintenanceStatus.COMPLETED) {
            throw new BusinessRuleException("Cannot update repair progress on a COMPLETED maintenance record");
        }
        if (record.getStatus() == MaintenanceStatus.PENDING_VERIFICATION) {
            throw new BusinessRuleException("Repair is already submitted and awaiting verification");
        }

        record.setStatus(MaintenanceStatus.IN_PROGRESS);
        String existing = record.getRepairNotes();
        String appended = existing == null || existing.isBlank()
                ? request.repairNotes().trim()
                : existing + "\n" + request.repairNotes().trim();
        record.setRepairNotes(appended);

        Equipment eq = record.getEquipment();
        eq.setStatus(EquipmentStatus.UNDER_MAINTENANCE);
        equipmentRepository.save(eq);

        MaintenanceRecord saved = maintenanceRecordRepository.save(record);
        auditLogService.record(principal, "UPDATE_REPAIR_PROGRESS", "MAINTENANCE", saved.getId(),
                "Technician logged repair progress");
        return toMaintenanceDto(saved);
    }

    @Transactional
    public MaintenanceDto submitRepairCompletion(Long maintenanceId, SubmitRepairRequest request, UserPrincipal principal) {
        MaintenanceRecord record = findMaintenance(maintenanceId);
        assertAssignedTechnicianOrAdmin(record, principal);

        if (record.getStatus() == MaintenanceStatus.COMPLETED) {
            throw new BusinessRuleException("Maintenance record is already completed");
        }

        record.setRepairNotes(request.repairNotes().trim());
        record.setCompletionNotes(request.completionNotes().trim());
        record.setCompletionDate(request.completionDate() != null ? request.completionDate() : LocalDate.now());
        record.setCompletedAt(Instant.now());
        // Equipment stays UNDER_MAINTENANCE until authorized Admin/Faculty verifies completion!
        record.setStatus(MaintenanceStatus.PENDING_VERIFICATION);

        MaintenanceRecord saved = maintenanceRecordRepository.save(record);

        notificationService.notifyUser(
                DEFAULT_ADMIN_USER_ID,
                "Repair Awaiting Verification",
                record.getEquipment().getName() + " repair submitted by " + principal.name() + ". Verify to restore AVAILABLE.",
                NotificationType.MAINTENANCE,
                saved.getId()
        );

        Long deptId = record.getEquipment().getLaboratory().getDepartment().getId();
        for (Faculty fac : facultyRepository.findByDepartmentId(deptId)) {
            notificationService.notifyUser(
                    fac.getUserId(),
                    "Repair Ready for Verification",
                    record.getEquipment().getName() + " repair submitted and awaits verification.",
                    NotificationType.MAINTENANCE,
                    saved.getId()
            );
        }

        auditLogService.record(principal, "SUBMIT_REPAIR_COMPLETION", "MAINTENANCE", saved.getId(),
                "Repair submitted; awaiting authorized verification");
        return toMaintenanceDto(saved);
    }

    @Transactional
    public MaintenanceDto verifyAndRestoreEquipment(Long maintenanceId, VerifyMaintenanceRequest request, UserPrincipal principal) {
        MaintenanceRecord record = findMaintenance(maintenanceId);
        SecurityUtils.assertSameDepartmentOrAdmin(
                principal, record.getEquipment().getLaboratory().getDepartment().getId(),
                "Cannot verify maintenance outside your department"
        );

        if (record.getStatus() != MaintenanceStatus.PENDING_VERIFICATION
                && record.getStatus() != MaintenanceStatus.IN_PROGRESS) {
            throw new BusinessRuleException("Maintenance must have repair progress or pending verification before final approval");
        }

        if (request != null && request.verificationNotes() != null && !request.verificationNotes().isBlank()) {
            String base = record.getCompletionNotes() != null ? record.getCompletionNotes() + " | Verified: " : "Verified: ";
            record.setCompletionNotes(base + request.verificationNotes().trim());
        }
        if (record.getCompletionDate() == null) {
            record.setCompletionDate(LocalDate.now());
        }
        if (record.getCompletedAt() == null) {
            record.setCompletedAt(Instant.now());
        }
        record.setStatus(MaintenanceStatus.COMPLETED);
        record.setVerifiedByUserId(principal.userId());
        record.setVerifiedAt(Instant.now());

        if (record.getFaultReport() != null && record.getFaultReport().getStatus() != FaultStatus.RESOLVED) {
            FaultReport fault = record.getFaultReport();
            fault.setStatus(FaultStatus.RESOLVED);
            fault.setResolutionNotes(record.getCompletionNotes() != null ? record.getCompletionNotes() : "Verified repair completed");
            fault.setResolvedAt(Instant.now());
            faultReportRepository.save(fault);

            notificationService.notifyUser(
                    fault.getReportedByUserId(),
                    "Fault Resolved",
                    record.getEquipment().getName() + " repaired, verified, and restored to AVAILABLE.",
                    NotificationType.MAINTENANCE,
                    fault.getId()
            );
        }

        Equipment equipment = record.getEquipment();
        equipment.setStatus(EquipmentStatus.AVAILABLE);
        equipmentRepository.save(equipment);

        MaintenanceRecord saved = maintenanceRecordRepository.save(record);
        for (Faculty fac : facultyRepository.findByDepartmentId(equipment.getLaboratory().getDepartment().getId())) {
            emailDispatchService.sendHtmlEmail(
                    fac.getEmail(),
                    "SmartLab AI - Maintenance Verified & Equipment Restored (" + equipment.getAssetCode() + ")",
                    EmailTemplateBuilder.maintenanceCompletion(fac.getName(), equipment, saved.getCompletionNotes())
            );
        }
        auditLogService.record(principal, "VERIFY_MAINTENANCE", "MAINTENANCE", saved.getId(),
                "Verified completion and restored " + equipment.getAssetCode() + " to AVAILABLE");
        return toMaintenanceDto(saved);
    }

    @Transactional
    public MaintenanceDto completeMaintenance(Long maintenanceId, CompleteMaintenanceRequest request, UserPrincipal principal) {
        MaintenanceRecord record = findMaintenance(maintenanceId);
        SecurityUtils.assertSameDepartmentOrAdmin(
                principal, record.getEquipment().getLaboratory().getDepartment().getId(),
                "Cannot complete maintenance outside your department"
        );

        record.setCompletionNotes(request.completionNotes().trim());
        record.setCompletionDate(LocalDate.now());
        record.setCompletedAt(Instant.now());
        record.setStatus(MaintenanceStatus.COMPLETED);
        record.setVerifiedByUserId(principal.userId());
        record.setVerifiedAt(Instant.now());

        if (record.getFaultReport() != null && record.getFaultReport().getStatus() != FaultStatus.RESOLVED) {
            FaultReport fault = record.getFaultReport();
            fault.setStatus(FaultStatus.RESOLVED);
            fault.setResolutionNotes(request.completionNotes().trim());
            fault.setResolvedAt(Instant.now());
            faultReportRepository.save(fault);
        }

        Equipment equipment = record.getEquipment();
        equipment.setStatus(EquipmentStatus.AVAILABLE);
        equipmentRepository.save(equipment);

        MaintenanceRecord saved = maintenanceRecordRepository.save(record);
        auditLogService.record(principal, "COMPLETE_MAINTENANCE", "MAINTENANCE", saved.getId(),
                "Completed maintenance for " + equipment.getAssetCode());
        return toMaintenanceDto(saved);
    }

    @Transactional
    public FaultReportDto resolveFault(Long faultId, ResolveFaultRequest request, UserPrincipal principal) {
        FaultReport fault = faultReportRepository.findById(faultId)
                .orElseThrow(() -> new ResourceNotFoundException("Fault report not found: " + faultId));

        Long deptId = fault.getEquipment().getLaboratory().getDepartment().getId();
        SecurityUtils.assertSameDepartmentOrAdmin(
                principal, deptId, "Cannot resolve faults outside your department"
        );

        fault.setStatus(FaultStatus.RESOLVED);
        fault.setResolutionNotes(request.resolutionNotes().trim());
        fault.setResolvedAt(Instant.now());

        Equipment equipment = fault.getEquipment();
        equipment.setStatus(EquipmentStatus.AVAILABLE);
        equipmentRepository.save(equipment);

        FaultReport saved = faultReportRepository.save(fault);

        List<MaintenanceRecord> linked = maintenanceRecordRepository
                .search(deptId, null, null, null, Pageable.unpaged()).getContent()
                .stream()
                .filter(m -> m.getFaultReport() != null && m.getFaultReport().getId().equals(faultId)
                        && m.getStatus() != MaintenanceStatus.COMPLETED)
                .toList();
        for (MaintenanceRecord m : linked) {
            m.setStatus(MaintenanceStatus.COMPLETED);
            m.setCompletionNotes(request.resolutionNotes().trim());
            m.setCompletionDate(LocalDate.now());
            m.setCompletedAt(Instant.now());
            m.setVerifiedByUserId(principal.userId());
            m.setVerifiedAt(Instant.now());
            maintenanceRecordRepository.save(m);
        }

        notificationService.notifyUser(
                fault.getReportedByUserId(),
                "Fault Resolved",
                equipment.getName() + " has been repaired and restored to AVAILABLE.",
                NotificationType.MAINTENANCE,
                saved.getId()
        );

        auditLogService.record(principal, "RESOLVE_FAULT", "FAULT_REPORT", saved.getId(),
                "Resolved fault and restored " + equipment.getAssetCode() + " to AVAILABLE");
        return toFaultDto(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<MaintenanceDto> searchMaintenance(
            UserPrincipal principal, Long requestedDeptId, Long technicianId,
            MaintenanceStatus status, String search, Pageable pageable) {
        Long deptId = SecurityUtils.resolveScopedDepartment(principal, requestedDeptId);
        return PagedResponse.from(
                maintenanceRecordRepository.search(deptId, technicianId, status, search, pageable),
                this::toMaintenanceDto
        );
    }

    @Transactional(readOnly = true)
    public MaintenanceDashboardDto getMaintenanceDashboard(UserPrincipal principal, Long requestedDeptId) {
        Long deptId = SecurityUtils.resolveScopedDepartment(principal, requestedDeptId);
        LocalDate today = LocalDate.now();
        LocalDate reminderHorizon = today.plusDays(3);

        List<MaintenanceRecord> allMaint = maintenanceRecordRepository
                .search(deptId, null, null, null, Pageable.unpaged()).getContent();

        List<MaintenanceDto> upcoming = allMaint.stream()
                .filter(m -> m.getStatus() != MaintenanceStatus.COMPLETED && !m.getScheduledDate().isBefore(today))
                .map(this::toMaintenanceDto)
                .toList();

        List<MaintenanceDto> overdue = allMaint.stream()
                .filter(m -> m.getStatus() != MaintenanceStatus.COMPLETED && m.getScheduledDate().isBefore(today))
                .map(this::toMaintenanceDto)
                .toList();

        List<MaintenanceDto> pendingVerif = allMaint.stream()
                .filter(m -> m.getStatus() == MaintenanceStatus.PENDING_VERIFICATION)
                .map(this::toMaintenanceDto)
                .toList();

        List<MaintenanceDto> completed = allMaint.stream()
                .filter(m -> m.getStatus() == MaintenanceStatus.COMPLETED)
                .map(this::toMaintenanceDto)
                .toList();

        List<PreventiveAlertDto> alerts = new ArrayList<>();
        for (MaintenanceRecord m : allMaint) {
            if (m.getStatus() == MaintenanceStatus.COMPLETED) continue;
            if (m.getScheduledDate().isBefore(today)) {
                alerts.add(new PreventiveAlertDto(
                        m.getId(), m.getEquipment().getId(), m.getEquipment().getName(),
                        m.getEquipment().getAssetCode(), m.getScheduledDate(), "OVERDUE",
                        "Overdue maintenance scheduled for " + m.getScheduledDate() + " on " + m.getEquipment().getName()
                ));
            } else if (!m.getScheduledDate().isAfter(reminderHorizon)) {
                alerts.add(new PreventiveAlertDto(
                        m.getId(), m.getEquipment().getId(), m.getEquipment().getName(),
                        m.getEquipment().getAssetCode(), m.getScheduledDate(), "DUE_SOON",
                        "Upcoming maintenance due on " + m.getScheduledDate() + " for " + m.getEquipment().getName()
                ));
            }
        }

        long openFaults = faultReportRepository.search(deptId, null, FaultStatus.REPORTED, null, null, null, Pageable.unpaged()).getTotalElements();
        long inProgFaults = faultReportRepository.search(deptId, null, FaultStatus.IN_PROGRESS, null, null, null, Pageable.unpaged()).getTotalElements();
        long resolvedFaults = faultReportRepository.search(deptId, null, FaultStatus.RESOLVED, null, null, null, Pageable.unpaged()).getTotalElements();

        return new MaintenanceDashboardDto(
                openFaults, inProgFaults, resolvedFaults,
                upcoming.size(), overdue.size(), pendingVerif.size(), completed.size(),
                upcoming, overdue, completed, pendingVerif, alerts
        );
    }

    @Transactional
    public int dispatchPreventiveReminders(UserPrincipal actor) {
        LocalDate today = LocalDate.now();
        LocalDate horizon = today.plusDays(3);
        List<MaintenanceRecord> all = maintenanceRecordRepository
                .search(null, null, null, null, Pageable.unpaged()).getContent();

        int sent = 0;
        for (MaintenanceRecord m : all) {
            if (m.getStatus() == MaintenanceStatus.COMPLETED) continue;
            if (!m.getScheduledDate().isAfter(horizon)) {
                boolean overdue = m.getScheduledDate().isBefore(today);
                String prefix = overdue ? "OVERDUE Maintenance Alert: " : "Upcoming Maintenance Reminder: ";
                String msg = prefix + m.getEquipment().getName() + " (" + m.getEquipment().getAssetCode()
                        + ") scheduled on " + m.getScheduledDate();

                notificationService.notifyUser(DEFAULT_ADMIN_USER_ID, prefix + m.getEquipment().getAssetCode(),
                        msg, NotificationType.MAINTENANCE, m.getId());
                if (m.getTechnician() != null && m.getTechnician().getUserId() != null) {
                    notificationService.notifyUser(m.getTechnician().getUserId(),
                            prefix + m.getEquipment().getAssetCode(), msg, NotificationType.MAINTENANCE, m.getId());
                }
                if (m.getTechnician() != null) {
                    emailDispatchService.sendHtmlEmail(
                            m.getTechnician().getEmail(),
                            prefix + m.getEquipment().getAssetCode(),
                            EmailTemplateBuilder.maintenanceReminder(m.getTechnician().getName(), m, overdue)
                    );
                }
                for (Faculty fac : facultyRepository.findByDepartmentId(m.getEquipment().getLaboratory().getDepartment().getId())) {
                    emailDispatchService.sendHtmlEmail(
                            fac.getEmail(),
                            prefix + m.getEquipment().getAssetCode(),
                            EmailTemplateBuilder.maintenanceReminder(fac.getName(), m, overdue)
                    );
                }
                sent++;
            }
        }
        auditLogService.record(actor, "DISPATCH_MAINTENANCE_REMINDERS", "MAINTENANCE", null,
                "Dispatched " + sent + " preventive maintenance reminder(s)");
        return sent;
    }

    private void validateTransition(MaintenanceStatus current, MaintenanceStatus target) {
        if (current == target) return;
        boolean allowed = switch (current) {
            case SCHEDULED -> target == MaintenanceStatus.IN_PROGRESS;
            case IN_PROGRESS -> target == MaintenanceStatus.PENDING_VERIFICATION || target == MaintenanceStatus.COMPLETED;
            case PENDING_VERIFICATION -> target == MaintenanceStatus.COMPLETED || target == MaintenanceStatus.IN_PROGRESS;
            case COMPLETED -> false;
        };
        if (!allowed) {
            throw new BusinessRuleException("Invalid maintenance status transition: " + current + " -> " + target);
        }
    }

    private void assertAssignedTechnicianOrAdmin(MaintenanceRecord record, UserPrincipal principal) {
        if (SecurityUtils.isAdmin(principal)) return;
        Technician tech = findTechnicianByPrincipal(principal);
        if (record.getTechnician() == null || !record.getTechnician().getId().equals(tech.getId())) {
            throw new AccessDeniedException("You are not assigned to this maintenance task");
        }
    }

    private Technician findTechnicianByPrincipal(UserPrincipal principal) {
        if (principal.userId() != null) {
            var byUser = technicianRepository.findByUserId(principal.userId());
            if (byUser.isPresent()) return byUser.get();
        }
        return technicianRepository.findByEmailIgnoreCase(principal.email())
                .orElseThrow(() -> new ResourceNotFoundException("Technician profile not found for " + principal.email()));
    }

    private MaintenanceRecord findMaintenance(Long id) {
        return maintenanceRecordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Maintenance record not found: " + id));
    }

    private FaultSeverity triageSeverity(String text) {
        return faultTriageProperties.classify(text);
    }

    public FaultReportDto toFaultDto(FaultReport f) {
        Equipment e = f.getEquipment();
        Laboratory l = e.getLaboratory();
        Department d = l.getDepartment();
        return new FaultReportDto(
                f.getId(), e.getId(), e.getName(), e.getAssetCode(), l.getName(),
                d.getId(), d.getCode(), f.getReportedByUserId(), f.getReporterName(),
                f.getReporterRole(), f.getTitle(), f.getDescription(), f.getCategory(),
                f.getSeverity(), f.getReportedDate(), f.getImageUrl(), f.getStatus(),
                f.getResolutionNotes(), f.getResolvedAt(), f.getCreatedAt(), f.getUpdatedAt()
        );
    }

    public MaintenanceDto toMaintenanceDto(MaintenanceRecord m) {
        Equipment e = m.getEquipment();
        Laboratory l = e.getLaboratory();
        Department d = l.getDepartment();
        return new MaintenanceDto(
                m.getId(), e.getId(), e.getName(), e.getAssetCode(), l.getName(),
                d.getId(), d.getCode(),
                m.getFaultReport() != null ? m.getFaultReport().getId() : null,
                m.getTechnician() != null ? m.getTechnician().getId() : null,
                m.getTechnician() != null ? m.getTechnician().getName() : null,
                m.getMaintenanceType(), m.getPriority(), m.getScheduledDate(),
                m.getDescription(), m.getMaintenanceNotes(), m.getRepairNotes(),
                m.getCompletionNotes(), m.getCompletionDate(), m.getStatus(),
                m.getCompletedAt(), m.getVerifiedByUserId(), m.getVerifiedAt(),
                m.getCreatedAt(), m.getUpdatedAt()
        );
    }
}
