package com.smartlab.business.service;

import com.smartlab.business.dto.BookingDtos.*;
import com.smartlab.business.dto.NotificationAuditDtos.AuditLogDto;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.entity.*;
import com.smartlab.business.entity.enums.*;
import com.smartlab.business.exception.*;
import com.smartlab.business.repository.*;
import com.smartlab.business.security.SecurityUtils;
import com.smartlab.business.security.UserPrincipal;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class BookingService {

    private static final List<BookingStatus> ACTIVE_SLOT_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.APPROVED, BookingStatus.IN_USE);

    private final BookingRepository bookingRepository;
    private final EquipmentRepository equipmentRepository;
    private final FacultyRepository facultyRepository;
    private final FaultReportRepository faultReportRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final SystemSettingsRepository systemSettingsRepository;
    private final StudentService studentService;
    private final FacultyService facultyService;
    private final NotificationService notificationService;
    private final EmailDispatchService emailDispatchService;
    private final TwilioSmsSimulatorService smsSimulatorService;
    private final AuditLogService auditLogService;

    public BookingService(
            BookingRepository bookingRepository,
            EquipmentRepository equipmentRepository,
            FacultyRepository facultyRepository,
            FaultReportRepository faultReportRepository,
            MaintenanceRecordRepository maintenanceRecordRepository,
            SystemSettingsRepository systemSettingsRepository,
            StudentService studentService,
            FacultyService facultyService,
            NotificationService notificationService,
            EmailDispatchService emailDispatchService,
            TwilioSmsSimulatorService smsSimulatorService,
            AuditLogService auditLogService) {
        this.bookingRepository = bookingRepository;
        this.equipmentRepository = equipmentRepository;
        this.facultyRepository = facultyRepository;
        this.faultReportRepository = faultReportRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.systemSettingsRepository = systemSettingsRepository;
        this.studentService = studentService;
        this.facultyService = facultyService;
        this.notificationService = notificationService;
        this.emailDispatchService = emailDispatchService;
        this.smsSimulatorService = smsSimulatorService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public BookingDto createBooking(CreateBookingRequest request, UserPrincipal principal) {
        if (request.bookingDate().isBefore(LocalDate.now())) {
            throw new BusinessRuleException("Booking date cannot be in the past");
        }
        if (!request.startTime().isBefore(request.endTime())) {
            throw new BusinessRuleException("Start time must be before end time");
        }

        int maxHours = systemSettingsRepository.findAll().stream()
                .findFirst().map(SystemSettings::getMaxBookingHours).orElse(3);
        long minutes = Duration.between(request.startTime(), request.endTime()).toMinutes();
        if (minutes > maxHours * 60L) {
            throw new BusinessRuleException("Booking duration cannot exceed " + maxHours + " hours");
        }

        Student student = studentService.findByPrincipal(principal);

        // Acquire row-level pessimistic write lock on the Equipment row to serialize
        // concurrent slot conflict checks even when no bookings exist yet for that slot.
        Equipment equipment = equipmentRepository.findByIdForUpdate(request.equipmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Equipment not found: " + request.equipmentId()));

        Long equipmentDeptId = equipment.getLaboratory().getDepartment().getId();
        SecurityUtils.assertSameDepartmentOrAdmin(
                principal, equipmentDeptId, "Equipment belongs to different department"
        );
        if (!student.getDepartment().getId().equals(equipmentDeptId)) {
            throw new DepartmentIsolationException("Equipment belongs to different department");
        }

        if (equipment.getStatus() != EquipmentStatus.AVAILABLE) {
            throw new BusinessRuleException("Equipment is currently not available for booking (status: " + equipment.getStatus() + ")");
        }

        if (faultReportRepository.existsByEquipmentIdAndStatusIn(
                equipment.getId(), List.of(FaultStatus.REPORTED, FaultStatus.IN_PROGRESS))) {
            throw new BusinessRuleException("Equipment has an active fault report and cannot be booked");
        }

        if (maintenanceRecordRepository.existsByEquipmentIdAndStatusInAndScheduledDateLessThanEqual(
                equipment.getId(), List.of(MaintenanceStatus.SCHEDULED, MaintenanceStatus.IN_PROGRESS), request.bookingDate())) {
            throw new BusinessRuleException("Equipment has an active maintenance hold for the selected date");
        }

        List<Booking> conflicts = bookingRepository.findConflictingBookingsForUpdate(
                equipment.getId(), request.bookingDate(), request.startTime(), request.endTime(), ACTIVE_SLOT_STATUSES);
        if (!conflicts.isEmpty()) {
            throw new SlotConflictException("Equipment slot already reserved for the selected date and time");
        }

        Booking booking = new Booking();
        booking.setStudent(student);
        booking.setEquipment(equipment);
        booking.setBookingDate(request.bookingDate());
        booking.setStartTime(request.startTime());
        booking.setEndTime(request.endTime());
        booking.setStatus(BookingStatus.PENDING);
        booking.setPurpose(request.purpose().trim());
        booking.setUrgent(request.urgent());
        booking.setQrPassCode("SL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());

        Booking saved = bookingRepository.save(booking);

        // Notify student confirmation + departmental faculty review queue
        notificationService.notifyUser(
                student.getUserId(),
                "Booking Request Submitted",
                "Reservation for " + equipment.getName() + " on " + request.bookingDate()
                        + " (" + request.startTime() + " - " + request.endTime() + ") is PENDING faculty review.",
                NotificationType.BOOKING,
                saved.getId()
        );

        emailDispatchService.sendHtmlEmail(
                student.getEmail(),
                "SmartLab AI - Booking Request Submitted (" + saved.getQrPassCode() + ")",
                EmailTemplateBuilder.bookingConfirmation(student.getName(), saved)
        );

        List<Faculty> deptFaculty = facultyRepository.findByDepartmentId(equipmentDeptId);
        for (Faculty fac : deptFaculty) {
            notificationService.notifyUser(
                    fac.getUserId(),
                    request.urgent() ? "Urgent Booking Request" : "New Booking Request",
                    student.getName() + " requested " + equipment.getName() + " on " + request.bookingDate(),
                    NotificationType.BOOKING,
                    saved.getId()
            );
        }

        auditLogService.record(principal, "CREATE_BOOKING", "BOOKING", saved.getId(),
                "Submitted PENDING booking for " + equipment.getAssetCode() + " on " + request.bookingDate()
                        + " (" + request.startTime() + "-" + request.endTime() + ")");
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<BookedSlotDto> getBookedSlots(Long equipmentId, LocalDate date, UserPrincipal principal) {
        Equipment equipment = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment not found: " + equipmentId));
        SecurityUtils.assertSameDepartmentOrAdmin(
                principal, equipment.getLaboratory().getDepartment().getId(),
                "Equipment belongs to different department"
        );
        return bookingRepository.findBookedSlotsForEquipmentOnDate(equipmentId, date, ACTIVE_SLOT_STATUSES)
                .stream()
                .map(b -> new BookedSlotDto(b.getStartTime(), b.getEndTime(), b.getStatus()))
                .toList();
    }

    @Transactional(readOnly = true)
    public PagedResponse<BookingDto> getMyBookings(UserPrincipal principal, BookingStatus status, Pageable pageable) {
        Student student = studentService.findByPrincipal(principal);
        return PagedResponse.from(bookingRepository.findByStudentId(student.getId(), status, pageable), this::toDto);
    }

    @Transactional(readOnly = true)
    public PagedResponse<BookingDto> getReviewQueue(UserPrincipal principal, Long requestedDeptId, BookingStatus status, String search, Pageable pageable) {
        Long deptId = SecurityUtils.resolveScopedDepartment(principal, requestedDeptId);
        BookingStatus resolvedStatus = status != null ? status : BookingStatus.PENDING;
        return PagedResponse.from(bookingRepository.searchBookings(deptId, resolvedStatus, search, pageable), this::toDto);
    }

    @Transactional(readOnly = true)
    public PagedResponse<BookingDto> searchAll(UserPrincipal principal, Long requestedDeptId,
                                               BookingStatus status, String search, Pageable pageable) {
        Long deptId = SecurityUtils.resolveScopedDepartment(principal, requestedDeptId);
        return PagedResponse.from(bookingRepository.searchBookings(deptId, status, search, pageable), this::toDto);
    }

    @Transactional(readOnly = true)
    public BookingDto getBookingById(Long bookingId, UserPrincipal principal) {
        Booking booking = findEntity(bookingId);
        assertCanViewBooking(booking, principal);
        return toDto(booking);
    }

    @Transactional(readOnly = true)
    public List<AuditLogDto> getBookingAuditHistory(Long bookingId, UserPrincipal principal) {
        Booking booking = findEntity(bookingId);
        assertCanViewBooking(booking, principal);
        return auditLogService.getHistoryForEntity("BOOKING", bookingId);
    }

    @Transactional
    public BookingDto cancelBooking(Long bookingId, UserPrincipal principal) {
        Booking booking = findEntity(bookingId);
        Student student = studentService.findByPrincipal(principal);
        if (!booking.getStudent().getId().equals(student.getId())) {
            throw new AccessDeniedException("You can only cancel your own booking");
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessRuleException("Only PENDING bookings can be cancelled");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        Booking saved = bookingRepository.save(booking);

        notificationService.notifyUser(
                student.getUserId(),
                "Booking Cancelled",
                "Your pending booking for " + saved.getEquipment().getName() + " has been cancelled.",
                NotificationType.BOOKING,
                saved.getId()
        );

        Long deptId = saved.getEquipment().getLaboratory().getDepartment().getId();
        for (Faculty fac : facultyRepository.findByDepartmentId(deptId)) {
            notificationService.notifyUser(
                    fac.getUserId(),
                    "Booking Request Cancelled",
                    student.getName() + " cancelled their pending request for " + saved.getEquipment().getName(),
                    NotificationType.BOOKING,
                    saved.getId()
            );
        }

        auditLogService.record(principal, "CANCEL_BOOKING", "BOOKING", saved.getId(), "Student cancelled pending booking");
        return toDto(saved);
    }

    @Transactional
    public BookingDto approveBooking(Long bookingId, ApproveBookingRequest request, UserPrincipal principal) {
        Booking booking = findEntity(bookingId);
        assertFacultyDepartmentAccess(booking, principal);

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessRuleException("Only PENDING bookings can be approved");
        }

        Faculty reviewer = facultyService.findByPrincipal(principal);
        booking.setStatus(BookingStatus.APPROVED);
        booking.setFacultyRemarks(request != null ? request.remarks() : null);
        booking.setReviewedByFaculty(reviewer);

        Booking saved = bookingRepository.save(booking);

        Student student = saved.getStudent();
        notificationService.notifyUser(
                student.getUserId(),
                "Booking Approved",
                "Your booking for " + saved.getEquipment().getName() + " (" + saved.getQrPassCode() + ") is approved.",
                NotificationType.BOOKING,
                saved.getId()
        );

        emailDispatchService.sendHtmlEmail(
                student.getEmail(),
                "SmartLab AI - Equipment Booking Approved (" + saved.getQrPassCode() + ")",
                EmailTemplateBuilder.bookingApproval(
                        student.getName(), saved,
                        request != null && request.remarks() != null ? request.remarks() : "Approved for lab session.")
        );
        smsSimulatorService.sendSms(student.getPhone(),
                "SmartLab AI: Booking " + saved.getQrPassCode() + " APPROVED for " + saved.getEquipment().getName());

        auditLogService.record(principal, "APPROVE_BOOKING", "BOOKING", saved.getId(), "Approved booking");
        return toDto(saved);
    }

    @Transactional
    public BookingDto rejectBooking(Long bookingId, RejectBookingRequest request, UserPrincipal principal) {
        Booking booking = findEntity(bookingId);
        assertFacultyDepartmentAccess(booking, principal);

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessRuleException("Only PENDING bookings can be rejected");
        }

        Faculty reviewer = facultyService.findByPrincipal(principal);
        booking.setStatus(BookingStatus.REJECTED);
        booking.setRejectionReason(request.reason().trim());
        booking.setFacultyRemarks(request.reason().trim());
        booking.setReviewedByFaculty(reviewer);

        Booking saved = bookingRepository.save(booking);

        Student student = saved.getStudent();
        notificationService.notifyUser(
                student.getUserId(),
                "Booking Rejected",
                "Your booking for " + saved.getEquipment().getName() + " was rejected: " + request.reason(),
                NotificationType.BOOKING,
                saved.getId()
        );

        emailDispatchService.sendHtmlEmail(
                student.getEmail(),
                "SmartLab AI - Equipment Booking Rejected",
                EmailTemplateBuilder.bookingRejection(student.getName(), saved, request.reason())
        );

        auditLogService.record(principal, "REJECT_BOOKING", "BOOKING", saved.getId(), "Reason: " + request.reason());
        return toDto(saved);
    }

    @Transactional
    public BookingDto issueBooking(Long bookingId, UserPrincipal principal) {
        Booking booking = findEntity(bookingId);
        assertFacultyDepartmentAccess(booking, principal);

        if (booking.getStatus() != BookingStatus.APPROVED) {
            throw new BusinessRuleException("Only APPROVED bookings can be issued");
        }

        Equipment equipment = booking.getEquipment();
        if (equipment.getStatus() == EquipmentStatus.FAULTY || equipment.getStatus() == EquipmentStatus.UNDER_MAINTENANCE) {
            throw new BusinessRuleException("Equipment cannot be issued while status is " + equipment.getStatus());
        }

        booking.setStatus(BookingStatus.IN_USE);
        booking.setIssuedAt(Instant.now());
        equipment.setStatus(EquipmentStatus.IN_USE);
        equipmentRepository.save(equipment);

        Booking saved = bookingRepository.save(booking);
        notificationService.notifyUser(
                saved.getStudent().getUserId(),
                "Equipment Issued",
                equipment.getName() + " checked out for your session.",
                NotificationType.BOOKING,
                saved.getId()
        );
        auditLogService.record(principal, "ISSUE_BOOKING", "BOOKING", saved.getId(), "Issued " + equipment.getAssetCode());
        return toDto(saved);
    }

    @Transactional
    public BookingDto completeBooking(Long bookingId, UserPrincipal principal) {
        Booking booking = findEntity(bookingId);
        assertFacultyDepartmentAccess(booking, principal);

        if (booking.getStatus() != BookingStatus.IN_USE) {
            throw new BusinessRuleException("Only IN_USE bookings can be completed");
        }

        booking.setStatus(BookingStatus.COMPLETED);
        booking.setCompletedAt(Instant.now());

        Equipment equipment = booking.getEquipment();
        if (equipment.getStatus() == EquipmentStatus.IN_USE) {
            equipment.setStatus(EquipmentStatus.AVAILABLE);
            equipmentRepository.save(equipment);
        }

        Booking saved = bookingRepository.save(booking);
        notificationService.notifyUser(
                saved.getStudent().getUserId(),
                "Session Completed",
                "Equipment session for " + equipment.getName() + " marked completed.",
                NotificationType.BOOKING,
                saved.getId()
        );
        auditLogService.record(principal, "COMPLETE_BOOKING", "BOOKING", saved.getId(), "Completed " + equipment.getAssetCode());
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public BookingDto verifyQrPass(String qrPassCode, UserPrincipal principal) {
        Booking booking = bookingRepository.findByQrPassCode(qrPassCode.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Invalid QR pass code: " + qrPassCode));
        assertFacultyDepartmentAccess(booking, principal);
        return toDto(booking);
    }

    private void assertCanViewBooking(Booking booking, UserPrincipal principal) {
        if ("STUDENT".equalsIgnoreCase(principal.role())) {
            Student student = studentService.findByPrincipal(principal);
            if (!booking.getStudent().getId().equals(student.getId())) {
                throw new DepartmentIsolationException("You are not authorized to view another student's booking");
            }
        } else {
            assertFacultyDepartmentAccess(booking, principal);
        }
    }

    private void assertFacultyDepartmentAccess(Booking booking, UserPrincipal principal) {
        Long deptId = booking.getEquipment().getLaboratory().getDepartment().getId();
        SecurityUtils.assertSameDepartmentOrAdmin(
                principal, deptId, "Cannot manage bookings belonging to a different department"
        );
    }

    private Booking findEntity(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));
    }

    private String buildBookingDecisionHtml(String studentName, Booking b, String decision, String note) {
        return """
                <div style="font-family:Arial,sans-serif;max-width:560px;margin:0 auto;padding:24px;background:#0f172a;color:#e2e8f0;border-radius:12px;">
                  <h2 style="color:#f97316;margin-top:0;">SmartLab AI Booking %s</h2>
                  <p>Hello %s,</p>
                  <p>Your reservation for <strong>%s</strong> (%s) on <strong>%s (%s - %s)</strong> has been <strong>%s</strong>.</p>
                  <p style="background:#1e293b;padding:12px;border-radius:8px;"><strong>Notes:</strong> %s</p>
                  <p style="font-size:13px;color:#94a3b8;">QR Pass Code: %s</p>
                </div>
                """.formatted(
                decision, studentName, b.getEquipment().getName(), b.getEquipment().getAssetCode(),
                b.getBookingDate(), b.getStartTime(), b.getEndTime(), decision, note, b.getQrPassCode()
        );
    }

    public BookingDto toDto(Booking b) {
        Equipment e = b.getEquipment();
        Laboratory l = e.getLaboratory();
        Department d = l.getDepartment();
        Student s = b.getStudent();
        return new BookingDto(
                b.getId(),
                s.getId(),
                s.getName(),
                s.getRegisterNumber(),
                s.getEmail(),
                e.getId(),
                e.getName(),
                e.getAssetCode(),
                l.getId(),
                l.getName(),
                d.getId(),
                d.getCode(),
                d.getName(),
                b.getBookingDate(),
                b.getStartTime(),
                b.getEndTime(),
                b.getStatus(),
                b.getPurpose(),
                b.isUrgent(),
                b.getFacultyRemarks(),
                b.getRejectionReason(),
                b.getReviewedByFaculty() != null ? b.getReviewedByFaculty().getName() : null,
                b.getQrPassCode(),
                b.getIssuedAt(),
                b.getCompletedAt(),
                b.getCreatedAt(),
                b.getUpdatedAt()
        );
    }
}
