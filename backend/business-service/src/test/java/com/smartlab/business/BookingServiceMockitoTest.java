package com.smartlab.business;

import com.smartlab.business.dto.BookingDtos.BookingDto;
import com.smartlab.business.dto.BookingDtos.CreateBookingRequest;
import com.smartlab.business.dto.BookingDtos.RejectBookingRequest;
import com.smartlab.business.entity.*;
import com.smartlab.business.entity.enums.*;
import com.smartlab.business.exception.BusinessRuleException;
import com.smartlab.business.exception.DepartmentIsolationException;
import com.smartlab.business.exception.SlotConflictException;
import com.smartlab.business.repository.*;
import com.smartlab.business.security.UserPrincipal;
import com.smartlab.business.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceMockitoTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private EquipmentRepository equipmentRepository;
    @Mock private FacultyRepository facultyRepository;
    @Mock private FaultReportRepository faultReportRepository;
    @Mock private MaintenanceRecordRepository maintenanceRecordRepository;
    @Mock private SystemSettingsRepository systemSettingsRepository;
    @Mock private StudentService studentService;
    @Mock private NotificationService notificationService;
    @Mock private EmailDispatchService emailDispatchService;
    @Mock private AuditLogService auditLogService;

    @Mock private FacultyService facultyService;

    @InjectMocks
    private BookingService bookingService;

    private Equipment buildEquipment(Long equipId, Long deptId, String deptCode, EquipmentStatus status) {
        Department dept = new Department();
        dept.setId(deptId);
        dept.setCode(deptCode);
        dept.setName(deptCode + " Dept");

        Laboratory lab = new Laboratory();
        lab.setId(10L);
        lab.setDepartment(dept);
        lab.setName("Main Lab");

        Equipment eq = new Equipment();
        eq.setId(equipId);
        eq.setLaboratory(lab);
        eq.setName("PowerEdge Server");
        eq.setAssetCode("EQ-100");
        eq.setStatus(status);
        return eq;
    }

    private Student buildStudent(Long id, Long userId, Long deptId, String deptCode) {
        Department dept = new Department();
        dept.setId(deptId);
        dept.setCode(deptCode);

        Student s = new Student();
        s.setId(id);
        s.setUserId(userId);
        s.setDepartment(dept);
        s.setName("Arun Kumar");
        s.setEmail("arun@smartlab.com");
        s.setRegisterNumber("717824F301");
        return s;
    }

    @Test
    void createBooking_rejectsFaultyEquipment_withBusinessRuleException() {
        UserPrincipal principal = new UserPrincipal(201L, "arun@smartlab.com", "Arun Kumar", "STUDENT", 1L, "CSE");
        Student student = buildStudent(1L, 201L, 1L, "CSE");
        Equipment faultyEquip = buildEquipment(5L, 1L, "CSE", EquipmentStatus.FAULTY);

        when(systemSettingsRepository.findAll()).thenReturn(List.of());
        when(studentService.findByPrincipal(principal)).thenReturn(student);
        when(equipmentRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(faultyEquip));

        CreateBookingRequest req = new CreateBookingRequest(
                5L, LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(11, 0), "Training GPU run", false);

        assertThatThrownBy(() -> bookingService.createBooking(req, principal))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("not available for booking");

        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createBooking_rejectsOverlappingSlot_withSlotConflictException() {
        UserPrincipal principal = new UserPrincipal(201L, "arun@smartlab.com", "Arun Kumar", "STUDENT", 1L, "CSE");
        Student student = buildStudent(1L, 201L, 1L, "CSE");
        Equipment availEquip = buildEquipment(5L, 1L, "CSE", EquipmentStatus.AVAILABLE);

        when(systemSettingsRepository.findAll()).thenReturn(List.of());
        when(studentService.findByPrincipal(principal)).thenReturn(student);
        when(equipmentRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(availEquip));
        when(faultReportRepository.existsByEquipmentIdAndStatusIn(eq(5L), anyList())).thenReturn(false);
        when(maintenanceRecordRepository.existsByEquipmentIdAndStatusInAndScheduledDateLessThanEqual(eq(5L), anyList(), any()))
                .thenReturn(false);
        when(bookingRepository.findConflictingBookingsForUpdate(eq(5L), any(), any(), any(), anyList()))
                .thenReturn(List.of(new Booking()));

        CreateBookingRequest req = new CreateBookingRequest(
                5L, LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(11, 0), "Overlapping slot", false);

        assertThatThrownBy(() -> bookingService.createBooking(req, principal))
                .isInstanceOf(SlotConflictException.class)
                .hasMessageContaining("already reserved");
    }

    @Test
    void rejectBooking_enforcesDepartmentIsolation_andPersistsRejectionReason() {
        UserPrincipal eeeFaculty = new UserPrincipal(102L, "eee@smartlab.com", "Dr. Sunita", "FACULTY", 2L, "EEE");
        Equipment cseEquip = buildEquipment(5L, 1L, "CSE", EquipmentStatus.AVAILABLE);
        Student cseStudent = buildStudent(1L, 201L, 1L, "CSE");

        Booking pending = new Booking();
        pending.setId(50L);
        pending.setEquipment(cseEquip);
        pending.setStudent(cseStudent);
        pending.setBookingDate(LocalDate.now().plusDays(1));
        pending.setStartTime(LocalTime.of(10, 0));
        pending.setEndTime(LocalTime.of(12, 0));
        pending.setStatus(BookingStatus.PENDING);

        when(bookingRepository.findById(50L)).thenReturn(Optional.of(pending));

        assertThatThrownBy(() -> bookingService.rejectBooking(50L, new RejectBookingRequest("Cross dept attempt"), eeeFaculty))
                .isInstanceOf(DepartmentIsolationException.class);

        UserPrincipal cseFaculty = new UserPrincipal(101L, "cse@smartlab.com", "Dr. S. Ramanujan", "FACULTY", 1L, "CSE");
        Faculty facEntity = new Faculty();
        facEntity.setId(1L);
        facEntity.setUserId(101L);
        facEntity.setName("Dr. S. Ramanujan");

        when(facultyService.findByPrincipal(cseFaculty)).thenReturn(facEntity);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        BookingDto rejected = bookingService.rejectBooking(50L, new RejectBookingRequest("Lab maintenance conflict"), cseFaculty);
        assertThat(rejected.status()).isEqualTo(BookingStatus.REJECTED);
        assertThat(rejected.rejectionReason()).isEqualTo("Lab maintenance conflict");
        verify(notificationService).notifyUser(eq(201L), contains("Rejected"), anyString(), eq(NotificationType.BOOKING), eq(50L));
    }
}
