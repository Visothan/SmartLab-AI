package com.smartlab.business;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartlab.business.dto.BookingDtos.CreateBookingRequest;
import com.smartlab.business.dto.FaultMaintenanceDtos.*;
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
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FaultMaintenanceLifecycleTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private LaboratoryRepository laboratoryRepository;
    @Autowired private EquipmentRepository equipmentRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private FacultyRepository facultyRepository;
    @Autowired private TechnicianRepository technicianRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private FaultReportRepository faultReportRepository;
    @Autowired private MaintenanceRecordRepository maintenanceRecordRepository;
    @Autowired private NotificationRepository notificationRepository;

    @Value("${smartlab.jwt.secret}")
    private String jwtSecret;

    private Department cseDept;
    private Equipment serverEquip;
    private Equipment auxEquip;
    private Technician tech;
    private String studentToken;
    private String facultyToken;
    private String techToken;
    private String adminToken;

    @BeforeEach
    void setup() {
        notificationRepository.deleteAll();
        maintenanceRecordRepository.deleteAll();
        faultReportRepository.deleteAll();
        bookingRepository.deleteAll();
        equipmentRepository.deleteAll();
        facultyRepository.deleteAll();
        studentRepository.deleteAll();
        technicianRepository.deleteAll();
        laboratoryRepository.deleteAll();
        departmentRepository.deleteAll();

        cseDept = new Department();
        cseDept.setName("Computer Science and Engineering");
        cseDept.setCode("CSE");
        cseDept.setStatus(RecordStatus.ACTIVE);
        cseDept = departmentRepository.save(cseDept);

        Laboratory lab = new Laboratory();
        lab.setDepartment(cseDept);
        lab.setName("AI & Deep Learning Lab");
        lab.setCode("CSE-LAB-01");
        lab.setLocation("Block A-301");
        lab.setCapacity(40);
        lab = laboratoryRepository.save(lab);

        serverEquip = new Equipment();
        serverEquip.setLaboratory(lab);
        serverEquip.setName("Dell PowerEdge Server #303");
        serverEquip.setAssetCode("EQ-CSE-303");
        serverEquip.setCategory("Computing Server");
        serverEquip.setStatus(EquipmentStatus.AVAILABLE);
        serverEquip = equipmentRepository.save(serverEquip);

        auxEquip = new Equipment();
        auxEquip.setLaboratory(lab);
        auxEquip.setName("Cisco Core Switch #304");
        auxEquip.setAssetCode("EQ-CSE-304");
        auxEquip.setCategory("Networking");
        auxEquip.setStatus(EquipmentStatus.AVAILABLE);
        auxEquip = equipmentRepository.save(auxEquip);

        Student student = new Student();
        student.setUserId(201L);
        student.setDepartment(cseDept);
        student.setName("Arun Kumar");
        student.setEmail("student@smartlab.com");
        student.setRegisterNumber("717824F301");
        student.setYearOfStudy(3);
        studentRepository.save(student);

        Faculty faculty = new Faculty();
        faculty.setUserId(101L);
        faculty.setDepartment(cseDept);
        faculty.setName("Dr. S. Ramanujan");
        faculty.setEmail("faculty@smartlab.com");
        faculty.setEmployeeCode("FAC-CSE-01");
        faculty.setDesignation("Professor");
        facultyRepository.save(faculty);

        tech = new Technician();
        tech.setUserId(301L);
        tech.setDepartment(cseDept);
        tech.setName("K. Ramanathan");
        tech.setEmail("tech.ramanathan@kce.ac.in");
        tech.setEmployeeCode("TECH-001");
        tech.setSpecialization("Servers & Power");
        tech = technicianRepository.save(tech);

        studentToken = mintToken(201L, "student@smartlab.com", "Arun Kumar", "STUDENT", cseDept.getId(), "CSE");
        facultyToken = mintToken(101L, "faculty@smartlab.com", "Dr. S. Ramanujan", "FACULTY", cseDept.getId(), "CSE");
        techToken = mintToken(301L, "tech.ramanathan@kce.ac.in", "K. Ramanathan", "TECHNICIAN", cseDept.getId(), "CSE");
        adminToken = mintToken(1L, "admin@smartlab.com", "System Admin", "ADMIN", null, null);
    }

    @Test
    void fullFaultToRepairLifecycle_withTechnicianSubmissionAndAuthorizedVerification() throws Exception {
        // 1. Student submits fault report with title, category, severity, reportedDate, optional imageUrl
        CreateFaultRequest faultReq = new CreateFaultRequest(
                serverEquip.getId(),
                "PSU Overheating & Voltage Drop",
                "Power supply unit emits smoke odor and trips breaker under GPU load.",
                "Electrical",
                FaultSeverity.CRITICAL,
                LocalDate.now(),
                "https://cdn.smartlab.local/faults/psu-303.png"
        );
        String faultJson = mockMvc.perform(post("/api/business/faults")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(faultReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("REPORTED"))
                .andExpect(jsonPath("$.data.title").value("PSU Overheating & Voltage Drop"))
                .andExpect(jsonPath("$.data.category").value("Electrical"))
                .andExpect(jsonPath("$.data.severity").value("CRITICAL"))
                .andReturn().getResponse().getContentAsString();
        Long faultId = objectMapper.readTree(faultJson).path("data").path("id").asLong();

        // Equipment is now FAULTY and cannot be booked; Admin, Faculty, and Technician are notified
        assertThat(equipmentRepository.findById(serverEquip.getId()).orElseThrow().getStatus())
                .isEqualTo(EquipmentStatus.FAULTY);
        assertThat(notificationRepository.countByUserIdAndReadFalse(1L)).isEqualTo(1L);
        assertThat(notificationRepository.countByUserIdAndReadFalse(101L)).isEqualTo(1L);
        assertThat(notificationRepository.countByUserIdAndReadFalse(301L)).isEqualTo(1L);

        CreateBookingRequest blockedBooking = new CreateBookingRequest(
                serverEquip.getId(), LocalDate.now().plusDays(1),
                LocalTime.of(10, 0), LocalTime.of(12, 0), "Cannot book faulty server", false);
        mockMvc.perform(post("/api/business/bookings")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(blockedBooking)))
                .andExpect(status().isBadRequest());

        // 2. Admin filters faults by severity & department and assigns technician
        mockMvc.perform(get("/api/business/faults")
                        .param("severity", "CRITICAL")
                        .param("departmentId", String.valueOf(cseDept.getId()))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));

        AssignFaultRequest assignReq = new AssignFaultRequest(
                tech.getId(), FaultSeverity.CRITICAL, LocalDate.now(), "Replace dual 1400W PSU module");
        String maintJson = mockMvc.perform(post("/api/business/faults/" + faultId + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(assignReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.priority").value("CRITICAL"))
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"))
                .andReturn().getResponse().getContentAsString();
        Long maintId = objectMapper.readTree(maintJson).path("data").path("id").asLong();

        assertThat(equipmentRepository.findById(serverEquip.getId()).orElseThrow().getStatus())
                .isEqualTo(EquipmentStatus.UNDER_MAINTENANCE);

        // Technician workload reflects 1 active IN_PROGRESS task
        mockMvc.perform(get("/api/business/technicians/workload")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].inProgressCount").value(1));

        // 3. Technician views assigned tasks, logs progress, and submits repair completion
        mockMvc.perform(get("/api/business/maintenance/my-tasks")
                        .header("Authorization", "Bearer " + techToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));

        mockMvc.perform(patch("/api/business/maintenance/" + maintId + "/progress")
                        .header("Authorization", "Bearer " + techToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new TechnicianProgressRequest("Removed damaged PSU, installing spare unit"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        mockMvc.perform(post("/api/business/maintenance/" + maintId + "/submit-repair")
                        .header("Authorization", "Bearer " + techToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SubmitRepairRequest("Replaced PSU and ran 30-min stress test",
                                        "Unit passed thermal and voltage stability test", LocalDate.now()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_VERIFICATION"));

        // Equipment remains UNDER_MAINTENANCE until authorized verification!
        assertThat(equipmentRepository.findById(serverEquip.getId()).orElseThrow().getStatus())
                .isEqualTo(EquipmentStatus.UNDER_MAINTENANCE);

        // Technician CANNOT self-verify or restore equipment to AVAILABLE (403 Forbidden)
        mockMvc.perform(post("/api/business/maintenance/" + maintId + "/verify")
                        .header("Authorization", "Bearer " + techToken))
                .andExpect(status().isForbidden());

        // 4. Authorized Admin verifies repair -> COMPLETED, fault RESOLVED, equipment AVAILABLE
        mockMvc.perform(post("/api/business/maintenance/" + maintId + "/verify")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VerifyMaintenanceRequest("Inspected and cleared"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.verifiedByUserId").value(1));

        assertThat(equipmentRepository.findById(serverEquip.getId()).orElseThrow().getStatus())
                .isEqualTo(EquipmentStatus.AVAILABLE);
        assertThat(faultReportRepository.findById(faultId).orElseThrow().getStatus())
                .isEqualTo(FaultStatus.RESOLVED);

        // Invalid backward transition on COMPLETED maintenance rejected
        mockMvc.perform(patch("/api/business/maintenance/" + maintId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateMaintenanceStatusRequest(MaintenanceStatus.IN_PROGRESS, "Reopen"))))
                .andExpect(status().isBadRequest());

        // Complete history preserved on equipment maintenance endpoint
        mockMvc.perform(get("/api/business/equipments/" + serverEquip.getId() + "/maintenance")
                        .header("Authorization", "Bearer " + facultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));
    }

    @Test
    void preventiveMaintenance_upcomingOverdueCompleted_andReminders() throws Exception {
        // Schedule upcoming preventive maintenance (tomorrow)
        ScheduleMaintenanceRequest upcoming = new ScheduleMaintenanceRequest(
                auxEquip.getId(), tech.getId(), MaintenanceType.CALIBRATION, FaultSeverity.LOW,
                LocalDate.now().plusDays(1), "Scheduled switch firmware & port calibration", "Check PoE ports");
        mockMvc.perform(post("/api/business/maintenance/schedule")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(upcoming)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("SCHEDULED"));

        // Seed an overdue preventive record directly to simulate past scheduled date
        MaintenanceRecord overdue = new MaintenanceRecord();
        overdue.setEquipment(serverEquip);
        overdue.setTechnician(tech);
        overdue.setMaintenanceType(MaintenanceType.PREVENTIVE);
        overdue.setPriority(FaultSeverity.HIGH);
        overdue.setScheduledDate(LocalDate.now().minusDays(2));
        overdue.setDescription("Overdue server thermal paste inspection");
        overdue.setStatus(MaintenanceStatus.SCHEDULED);
        maintenanceRecordRepository.save(overdue);

        // Dashboard shows upcoming, overdue, and alerts
        mockMvc.perform(get("/api/business/maintenance/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.upcomingPreventiveCount").value(1))
                .andExpect(jsonPath("$.data.overduePreventiveCount").value(1))
                .andExpect(jsonPath("$.data.alerts.length()").value(2));

        // Dispatch reminders notifies admin and technician
        mockMvc.perform(post("/api/business/maintenance/preventive/reminders")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sentCount").value(2));

        assertThat(notificationRepository.countByUserIdAndReadFalse(1L)).isEqualTo(2L);
        assertThat(notificationRepository.countByUserIdAndReadFalse(301L)).isGreaterThanOrEqualTo(2L);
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
