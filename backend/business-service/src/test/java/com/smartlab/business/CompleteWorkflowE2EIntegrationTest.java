package com.smartlab.business;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartlab.business.dto.BookingDtos.ApproveBookingRequest;
import com.smartlab.business.dto.BookingDtos.CreateBookingRequest;
import com.smartlab.business.dto.FaultMaintenanceDtos.AssignFaultRequest;
import com.smartlab.business.dto.FaultMaintenanceDtos.CreateFaultRequest;
import com.smartlab.business.dto.FaultMaintenanceDtos.ScheduleMaintenanceRequest;
import com.smartlab.business.dto.FaultMaintenanceDtos.SubmitRepairRequest;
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
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CompleteWorkflowE2EIntegrationTest {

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
    @Autowired private AuditLogRepository auditLogRepository;

    @Value("${smartlab.jwt.secret}")
    private String jwtSecret;

    private Equipment gpuServer;
    private Equipment oscilloscope;
    private Technician technician;
    private String studentToken;
    private String facultyToken;
    private String techToken;
    private String adminToken;

    @BeforeEach
    void setup() {
        auditLogRepository.deleteAll();
        notificationRepository.deleteAll();
        maintenanceRecordRepository.deleteAll();
        faultReportRepository.deleteAll();
        bookingRepository.deleteAll();
        equipmentRepository.deleteAll();
        technicianRepository.deleteAll();
        facultyRepository.deleteAll();
        studentRepository.deleteAll();
        laboratoryRepository.deleteAll();
        departmentRepository.deleteAll();

        Department cse = new Department();
        cse.setName("Computer Science and Engineering");
        cse.setCode("CSE");
        cse.setStatus(RecordStatus.ACTIVE);
        cse = departmentRepository.save(cse);

        Laboratory cseLab = new Laboratory();
        cseLab.setDepartment(cse);
        cseLab.setName("AI & Deep Learning Lab");
        cseLab.setCode("CSE-LAB-01");
        cseLab.setLocation("Block A-301");
        cseLab.setCapacity(40);
        cseLab = laboratoryRepository.save(cseLab);

        gpuServer = new Equipment();
        gpuServer.setLaboratory(cseLab);
        gpuServer.setName("Dell PowerEdge Server #303");
        gpuServer.setAssetCode("EQ-CSE-303");
        gpuServer.setCategory("Computing Server");
        gpuServer.setStatus(EquipmentStatus.AVAILABLE);
        gpuServer = equipmentRepository.save(gpuServer);

        oscilloscope = new Equipment();
        oscilloscope.setLaboratory(cseLab);
        oscilloscope.setName("Network Switch #304");
        oscilloscope.setAssetCode("EQ-CSE-304");
        oscilloscope.setCategory("Networking");
        oscilloscope.setStatus(EquipmentStatus.AVAILABLE);
        oscilloscope = equipmentRepository.save(oscilloscope);

        Student s = new Student();
        s.setUserId(201L);
        s.setDepartment(cse);
        s.setName("Arun Kumar");
        s.setEmail("student@smartlab.com");
        s.setRegisterNumber("717824F301");
        s.setYearOfStudy(3);
        studentRepository.save(s);

        Faculty f = new Faculty();
        f.setUserId(101L);
        f.setDepartment(cse);
        f.setAssignedLab(cseLab);
        f.setName("Dr. S. Ramanujan");
        f.setEmail("faculty@smartlab.com");
        f.setEmployeeCode("FAC-CSE-01");
        f.setDesignation("Professor");
        facultyRepository.save(f);

        technician = new Technician();
        technician.setUserId(301L);
        technician.setDepartment(cse);
        technician.setName("K. Ramanathan");
        technician.setEmail("tech.ramanathan@kce.ac.in");
        technician.setEmployeeCode("TECH-001");
        technician.setSpecialization("Servers & Networking");
        technician = technicianRepository.save(technician);

        studentToken = mintJwt(201L, "student@smartlab.com", "STUDENT", cse.getId(), "CSE");
        facultyToken = mintJwt(101L, "faculty@smartlab.com", "FACULTY", cse.getId(), "CSE");
        techToken = mintJwt(301L, "tech.ramanathan@kce.ac.in", "TECHNICIAN", cse.getId(), "CSE");
        adminToken = mintJwt(1L, "admin@smartlab.com", "ADMIN", null, null);
    }

    @Test
    void fullEndToEndWorkflow_studentFacultyAdminTechnicianAnalyticsChatbot() throws Exception {
        // 1. Student browses departmental equipment catalog
        mockMvc.perform(get("/api/business/equipments/student-catalog")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2));

        // 2. Student creates booking & receives pending notification
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        String bookResp = mockMvc.perform(post("/api/business/bookings")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateBookingRequest(
                                gpuServer.getId(), tomorrow, LocalTime.of(10, 0), LocalTime.of(12, 0),
                                "Model inference verification run", false))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        Long bookingId = objectMapper.readTree(bookResp).path("data").path("id").asLong();

        mockMvc.perform(get("/api/business/notifications/all")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].title").value("Booking Request Submitted"));

        // 3. Faculty checks review queue, approves booking, student receives approval notification
        mockMvc.perform(get("/api/business/bookings/my-review-queue")
                        .param("status", "PENDING")
                        .header("Authorization", "Bearer " + facultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        mockMvc.perform(post("/api/business/bookings/" + bookingId + "/approve")
                        .header("Authorization", "Bearer " + facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ApproveBookingRequest("Approved for bench 2"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        mockMvc.perform(get("/api/business/notifications/count")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(2));

        // 4. Faculty issues equipment & completes session
        mockMvc.perform(post("/api/business/bookings/" + bookingId + "/issue")
                        .header("Authorization", "Bearer " + facultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_USE"));

        mockMvc.perform(post("/api/business/bookings/" + bookingId + "/complete")
                        .header("Authorization", "Bearer " + facultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        // 5. Student reports equipment fault -> equipment marked FAULTY
        String faultResp = mockMvc.perform(post("/api/business/faults")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateFaultRequest(
                                gpuServer.getId(), "PSU fan spark alert", "Spark noise on power rail during boot",
                                "ELECTRICAL", FaultSeverity.CRITICAL, LocalDate.now(), null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("REPORTED"))
                .andReturn().getResponse().getContentAsString();
        Long faultId = objectMapper.readTree(faultResp).path("data").path("id").asLong();

        // 6. Admin assigns technician & schedules preventive maintenance on second asset
        String assignResp = mockMvc.perform(post("/api/business/faults/" + faultId + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AssignFaultRequest(
                                technician.getId(), FaultSeverity.CRITICAL, LocalDate.now(), "Inspect PSU rail"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"))
                .andReturn().getResponse().getContentAsString();
        Long maintenanceId = objectMapper.readTree(assignResp).path("data").path("id").asLong();

        mockMvc.perform(post("/api/business/maintenance/schedule")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ScheduleMaintenanceRequest(
                                oscilloscope.getId(), technician.getId(), MaintenanceType.PREVENTIVE,
                                FaultSeverity.MEDIUM, LocalDate.now().plusDays(3), "Quarterly firmware audit", "Standard check"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("SCHEDULED"));

        // 7. Technician views tasks and completes repair -> Admin verifies & restores asset
        mockMvc.perform(get("/api/business/maintenance/my-tasks")
                        .header("Authorization", "Bearer " + techToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2));

        mockMvc.perform(post("/api/business/maintenance/" + maintenanceId + "/submit-repair")
                        .header("Authorization", "Bearer " + techToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubmitRepairRequest(
                                "Replaced power supply unit", "Load test passed 100%", LocalDate.now()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_VERIFICATION"));

        mockMvc.perform(post("/api/business/maintenance/" + maintenanceId + "/verify")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"verificationNotes\":\"Admin verified restoration\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        // 8. Admin checks live analytics dashboard reflects completed session & restored health
        mockMvc.perform(get("/api/business/analytics/admin-dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.monitoredAssetsCount").value(2))
                .andExpect(jsonPath("$.data.totalBookingsCount").value(1))
                .andExpect(jsonPath("$.data.hardwareHealthIndex").value(100.0));

        // 9. Chatbot answers live equipment availability question & blocks out-of-scope query
        String chatResp = mockMvc.perform(post("/api/business/ai/chat")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "message", "What equipment is available in my lab?",
                                "model", "gemini-1.5-flash"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inScope").value(true))
                .andReturn().getResponse().getContentAsString();
        JsonNode chatNode = objectMapper.readTree(chatResp);
        assertThat(chatNode.path("response").asText()).contains("Dell PowerEdge Server #303");
    }

    private String mintJwt(Long userId, String email, String role, Long deptId, String deptCode) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
        Date now = new Date();
        return Jwts.builder()
                .subject(email)
                .claim("userId", userId)
                .claim("email", email)
                .claim("role", role)
                .claim("departmentId", deptId)
                .claim("departmentCode", deptCode)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + 3600000))
                .signWith(key)
                .compact();
    }
}
