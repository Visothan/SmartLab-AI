package com.smartlab.business;

import com.smartlab.business.dto.FaultMaintenanceDtos.FaultReportDto;
import com.smartlab.business.dto.FaultMaintenanceDtos.SubmitRepairRequest;
import com.smartlab.business.entity.*;
import com.smartlab.business.entity.enums.*;
import com.smartlab.business.exception.BusinessRuleException;
import com.smartlab.business.repository.*;
import com.smartlab.business.security.UserPrincipal;
import com.smartlab.business.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FaultMaintenanceServiceMockitoTest {

    @Mock private FaultReportRepository faultReportRepository;
    @Mock private MaintenanceRecordRepository maintenanceRecordRepository;
    @Mock private EquipmentRepository equipmentRepository;
    @Mock private TechnicianRepository technicianRepository;
    @Mock private FacultyRepository facultyRepository;
    @Mock private NotificationService notificationService;
    @Mock private EmailDispatchService emailDispatchService;
    @Mock private TwilioSmsSimulatorService smsSimulatorService;
    @Mock private AuditLogService auditLogService;
    @Mock private com.smartlab.business.config.FaultTriageProperties faultTriageProperties;

    @InjectMocks
    private FaultMaintenanceService faultMaintenanceService;

    @Test
    void submitRepairCompletion_transitionsToPendingVerification_withoutAutoRestoringAvailable() {
        Department dept = new Department();
        dept.setId(1L);
        dept.setCode("CSE");

        Laboratory lab = new Laboratory();
        lab.setId(1L);
        lab.setName("AI Lab");
        lab.setDepartment(dept);

        Equipment eq = new Equipment();
        eq.setId(10L);
        eq.setName("GPU Server");
        eq.setAssetCode("EQ-303");
        eq.setLaboratory(lab);
        eq.setStatus(EquipmentStatus.UNDER_MAINTENANCE);

        Technician tech = new Technician();
        tech.setId(2L);
        tech.setUserId(301L);
        tech.setName("K. Ramanathan");
        tech.setEmail("tech@kce.ac.in");

        MaintenanceRecord rec = new MaintenanceRecord();
        rec.setId(99L);
        rec.setEquipment(eq);
        rec.setTechnician(tech);
        rec.setStatus(MaintenanceStatus.IN_PROGRESS);
        rec.setMaintenanceType(MaintenanceType.CORRECTIVE);
        rec.setScheduledDate(LocalDate.now());
        rec.setDescription("Thermal paste & PSU replacement");

        when(maintenanceRecordRepository.findById(99L)).thenReturn(Optional.of(rec));
        when(technicianRepository.findByUserId(301L)).thenReturn(Optional.of(tech));
        when(maintenanceRecordRepository.save(any(MaintenanceRecord.class))).thenAnswer(inv -> inv.getArgument(0));
        when(facultyRepository.findByDepartmentId(1L)).thenReturn(List.of());

        UserPrincipal techPrincipal = new UserPrincipal(301L, "tech@kce.ac.in", "K. Ramanathan", "TECHNICIAN", 1L, "CSE");
        var res = faultMaintenanceService.submitRepairCompletion(
                99L, new SubmitRepairRequest("Replaced fan module", "Bench stress test passed", LocalDate.now()), techPrincipal);

        assertThat(res.status()).isEqualTo(MaintenanceStatus.PENDING_VERIFICATION);
        assertThat(eq.getStatus()).isEqualTo(EquipmentStatus.UNDER_MAINTENANCE);
        verify(equipmentRepository, never()).save(any());
    }

    @Test
    void verifyAndRestoreEquipment_rejectsPrematureVerification_whenScheduled() {
        Department dept = new Department();
        dept.setId(1L);
        Laboratory lab = new Laboratory();
        lab.setDepartment(dept);
        Equipment eq = new Equipment();
        eq.setLaboratory(lab);

        MaintenanceRecord rec = new MaintenanceRecord();
        rec.setId(99L);
        rec.setEquipment(eq);
        rec.setStatus(MaintenanceStatus.SCHEDULED);
        when(maintenanceRecordRepository.findById(99L)).thenReturn(Optional.of(rec));

        UserPrincipal admin = new UserPrincipal(1L, "admin@smartlab.com", "System Admin", "ADMIN", null, null);
        assertThatThrownBy(() -> faultMaintenanceService.verifyAndRestoreEquipment(99L, null, admin))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("pending verification");
    }
}
