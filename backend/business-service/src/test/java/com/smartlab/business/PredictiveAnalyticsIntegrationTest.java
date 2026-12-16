package com.smartlab.business;

import com.smartlab.business.entity.*;
import com.smartlab.business.entity.enums.*;
import com.smartlab.business.repository.*;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Date;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PredictiveAnalyticsIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private LaboratoryRepository laboratoryRepository;
    @Autowired private EquipmentRepository equipmentRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private FacultyRepository facultyRepository;
    @Autowired private TechnicianRepository technicianRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private FaultReportRepository faultReportRepository;
    @Autowired private MaintenanceRecordRepository maintenanceRecordRepository;
    @Autowired private SystemSettingsRepository systemSettingsRepository;

    @Value("${smartlab.jwt.secret}")
    private String jwtSecret;

    private Department cseDept;
    private Department eeeDept;
    private Equipment eq1;
    private Equipment eq2;
    private Equipment eq3;
    private Equipment eq4;
    private Student s1;
    private String adminToken;
    private String cseFacultyToken;
    private String studentToken;

    @BeforeEach
    void setup() {
        maintenanceRecordRepository.deleteAll();
        faultReportRepository.deleteAll();
        bookingRepository.deleteAll();
        equipmentRepository.deleteAll();
        facultyRepository.deleteAll();
        studentRepository.deleteAll();
        technicianRepository.deleteAll();
        laboratoryRepository.deleteAll();
        departmentRepository.deleteAll();
        systemSettingsRepository.deleteAll();

        SystemSettings settings = new SystemSettings();
        settings.setInstitutionName("KCE SmartLab");
        settings.setOperatingHoursStart("08:30");
        settings.setOperatingHoursEnd("18:00");
        settings.setMaxBookingHours(3);
        systemSettingsRepository.save(settings);

        cseDept = new Department();
        cseDept.setName("Computer Science");
        cseDept.setCode("CSE");
        cseDept.setStatus(RecordStatus.ACTIVE);
        cseDept = departmentRepository.save(cseDept);

        eeeDept = new Department();
        eeeDept.setName("Electrical Engineering");
        eeeDept.setCode("EEE");
        eeeDept.setStatus(RecordStatus.ACTIVE);
        eeeDept = departmentRepository.save(eeeDept);

        Laboratory cseLab = new Laboratory();
        cseLab.setDepartment(cseDept);
        cseLab.setName("AI Lab");
        cseLab.setCode("CSE-LAB-01");
        cseLab.setLocation("A-301");
        cseLab.setCapacity(30);
        cseLab = laboratoryRepository.save(cseLab);

        Laboratory eeeLab = new Laboratory();
        eeeLab.setDepartment(eeeDept);
        eeeLab.setName("Machines Lab");
        eeeLab.setCode("EEE-LAB-01");
        eeeLab.setLocation("D-101");
        eeeLab.setCapacity(25);
        eeeLab = laboratoryRepository.save(eeeLab);

        eq1 = makeEquip(cseLab, "Dell PowerEdge #303", "EQ-CSE-303", EquipmentStatus.AVAILABLE);
        eq2 = makeEquip(cseLab, "NVIDIA DGX #304", "EQ-CSE-304", EquipmentStatus.AVAILABLE);
        eq3 = makeEquip(eeeLab, "Tektronix Scope #100", "EQ-EEE-100", EquipmentStatus.FAULTY);
        eq4 = makeEquip(eeeLab, "AC Motor Rig #101", "EQ-EEE-101", EquipmentStatus.AVAILABLE);

        s1 = new Student();
        s1.setUserId(201L);
        s1.setDepartment(cseDept);
        s1.setName("Arun Kumar");
        s1.setEmail("student@smartlab.com");
        s1.setRegisterNumber("717824F301");
        s1.setYearOfStudy(3);
        s1 = studentRepository.save(s1);

        adminToken = mintToken(1L, "admin@smartlab.com", "System Admin", "ADMIN", null, null);
        cseFacultyToken = mintToken(101L, "faculty@smartlab.com", "Dr. S. Ramanujan", "FACULTY", cseDept.getId(), "CSE");
        studentToken = mintToken(201L, "student@smartlab.com", "Arun Kumar", "STUDENT", cseDept.getId(), "CSE");
    }

    @Test
    void computesAllEightMetricsDynamically_fromLiveDatabaseRecords() throws Exception {
        // Baseline check with 0 bookings and 0 fault rows (eq3 is FAULTY by status -> 3/4 healthy = 75.0%)
        mockMvc.perform(get("/api/business/analytics/admin-dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.monitoredAssetsCount").value(4))
                .andExpect(jsonPath("$.data.equipmentUsageLoad").value(0.0))
                .andExpect(jsonPath("$.data.hardwareHealthIndex").value(75.0))
                .andExpect(jsonPath("$.data.aiConfidenceIndicator").value(95.2))
                .andExpect(jsonPath("$.data.aiConfidenceLabel").value(containsString("Not ML Accuracy")));

        // Seed 3 bookings: 2 APPROVED on eq1 (Wed), 1 PENDING on eq2 (Thu)
        LocalDate nextWed = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.WEDNESDAY));
        LocalDate nextThu = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.THURSDAY));

        makeBooking(eq1, nextWed, LocalTime.of(9, 0), LocalTime.of(11, 0), BookingStatus.APPROVED, "SL-A1");
        makeBooking(eq1, nextWed, LocalTime.of(14, 0), LocalTime.of(16, 0), BookingStatus.IN_USE, "SL-A2");
        makeBooking(eq2, nextThu, LocalTime.of(10, 0), LocalTime.of(12, 0), BookingStatus.PENDING, "SL-A3");

        // Seed 1 active fault on eq3 (CRITICAL) and 1 active maintenance hold on eq4 (even though eq4 status is AVAILABLE)
        FaultReport fault = new FaultReport();
        fault.setEquipment(eq3);
        fault.setReportedByUserId(201L);
        fault.setReporterName("Arun Kumar");
        fault.setReporterRole("STUDENT");
        fault.setTitle("Short circuit spark");
        fault.setDescription("Sparking terminal on channel 1");
        fault.setCategory("Electrical");
        fault.setSeverity(FaultSeverity.CRITICAL);
        fault.setReportedDate(LocalDate.now());
        fault.setStatus(FaultStatus.REPORTED);
        faultReportRepository.save(fault);

        MaintenanceRecord hold = new MaintenanceRecord();
        hold.setEquipment(eq4);
        hold.setMaintenanceType(MaintenanceType.CALIBRATION);
        hold.setPriority(FaultSeverity.MEDIUM);
        hold.setScheduledDate(LocalDate.now());
        hold.setDescription("Active calibration hold");
        hold.setStatus(MaintenanceStatus.IN_PROGRESS);
        maintenanceRecordRepository.save(hold);

        // Expected dynamic calculations:
        // - Monitored assets = 4
        // - Unique equipment with APPROVED or IN_USE = 1 (eq1) -> Usage Load = 1/4 * 100 = 25.0%
        // - Healthy assets = 2 (eq1, eq2; eq3 is FAULTY & eq4 has active IN_PROGRESS hold) -> Health Index = 50.0%
        // - AI Confidence = min(99.8, max(90.0, 95.2 + 0.1*3 - 0.25*1)) = 95.25 -> 95.3
        // - eq1 reservedMinutes = 240 mins
        mockMvc.perform(get("/api/business/analytics/admin-dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.monitoredAssetsCount").value(4))
                .andExpect(jsonPath("$.data.healthyAssetsCount").value(2))
                .andExpect(jsonPath("$.data.equipmentUsageLoad").value(25.0))
                .andExpect(jsonPath("$.data.hardwareHealthIndex").value(50.0))
                .andExpect(jsonPath("$.data.aiConfidenceIndicator").value(95.3))
                .andExpect(jsonPath("$.data.totalBookingsCount").value(3))
                .andExpect(jsonPath("$.data.pendingBookingsCount").value(1))
                .andExpect(jsonPath("$.data.activeFaultsCount").value(1))
                .andExpect(jsonPath("$.data.peakDemandDays[0]").value("Wed"))
                .andExpect(jsonPath("$.data.weeklyDemandSeries.length()").value(7))
                .andExpect(jsonPath("$.data.departmentComparisons.length()").value(2))
                .andExpect(jsonPath("$.data.assetUtilizationLoad[0].assetCode").value("EQ-CSE-303"))
                .andExpect(jsonPath("$.data.assetUtilizationLoad[0].reservedMinutes").value(240))
                .andExpect(jsonPath("$.data.technicianPriorityQueue.length()").value(1))
                .andExpect(jsonPath("$.data.technicianPriorityQueue[0].severity").value("CRITICAL"))
                .andExpect(jsonPath("$.data.faultSeverityDistribution[0].count").value(1))
                .andExpect(jsonPath("$.data.demandForecast.frequentlyRequestedEquipment[0].assetCode").value("EQ-CSE-303"));
    }

    @Test
    void rbacAndDepartmentIsolation_onAnalyticsEndpoints() throws Exception {
        mockMvc.perform(get("/api/business/analytics/admin-dashboard")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/business/analytics/department")
                        .param("departmentId", String.valueOf(eeeDept.getId()))
                        .header("Authorization", "Bearer " + cseFacultyToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/business/analytics/department")
                        .header("Authorization", "Bearer " + cseFacultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.monitoredAssetsCount").value(2));
    }

    private Equipment makeEquip(Laboratory lab, String name, String assetCode, EquipmentStatus status) {
        Equipment e = new Equipment();
        e.setLaboratory(lab);
        e.setName(name);
        e.setAssetCode(assetCode);
        e.setCategory("Lab Hardware");
        e.setStatus(status);
        return equipmentRepository.save(e);
    }

    private void makeBooking(Equipment eq, LocalDate date, LocalTime start, LocalTime end, BookingStatus status, String qr) {
        Booking b = new Booking();
        b.setStudent(s1);
        b.setEquipment(eq);
        b.setBookingDate(date);
        b.setStartTime(start);
        b.setEndTime(end);
        b.setStatus(status);
        b.setPurpose("Lab experiment");
        b.setQrPassCode(qr);
        bookingRepository.save(b);
    }

    private String mintToken(Long userId, String email, String name, String role, Long deptId, String deptCode) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
        var builder = Jwts.builder()
                .subject(email)
                .claim("userId", userId)
                .claim("name", name)
                .claim("email", email)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600_000));
        if (deptId != null) builder.claim("departmentId", deptId);
        if (deptCode != null) builder.claim("departmentCode", deptCode);
        return builder.signWith(key).compact();
    }
}
