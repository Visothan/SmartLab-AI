package com.smartlab.business;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartlab.business.dto.BookingDtos.CreateBookingRequest;
import com.smartlab.business.dto.BookingDtos.RejectBookingRequest;
import com.smartlab.business.dto.DashboardAiDtos.ChatRequest;
import com.smartlab.business.dto.FaultMaintenanceDtos.*;
import com.smartlab.business.entity.*;
import com.smartlab.business.entity.enums.EquipmentStatus;
import com.smartlab.business.entity.enums.RecordStatus;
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
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SmartLabServiceIntegrationTest {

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

    @Value("${smartlab.jwt.secret}")
    private String jwtSecret;

    private Department cseDept;
    private Department eeeDept;
    private Equipment cseEquipment;
    private Equipment eeeEquipment;
    private Technician tech;
    private String cseStudentToken;
    private String cseFacultyToken;
    private String eeeFacultyToken;
    private String adminToken;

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

        cseDept = new Department();
        cseDept.setName("Computer Science and Engineering");
        cseDept.setCode("CSE");
        cseDept.setStatus(RecordStatus.ACTIVE);
        cseDept = departmentRepository.save(cseDept);

        eeeDept = new Department();
        eeeDept.setName("Electrical and Electronics Engineering");
        eeeDept.setCode("EEE");
        eeeDept.setStatus(RecordStatus.ACTIVE);
        eeeDept = departmentRepository.save(eeeDept);

        Laboratory cseLab = new Laboratory();
        cseLab.setDepartment(cseDept);
        cseLab.setName("AI & Deep Learning Lab");
        cseLab.setCode("CSE-LAB-1");
        cseLab.setLocation("Block A-301");
        cseLab.setCapacity(30);
        cseLab = laboratoryRepository.save(cseLab);

        Laboratory eeeLab = new Laboratory();
        eeeLab.setDepartment(eeeDept);
        eeeLab.setName("Measurements Lab");
        eeeLab.setCode("EEE-LAB-1");
        eeeLab.setLocation("Block D-102");
        eeeLab.setCapacity(25);
        eeeLab = laboratoryRepository.save(eeeLab);

        cseEquipment = new Equipment();
        cseEquipment.setLaboratory(cseLab);
        cseEquipment.setName("Dell PowerEdge Server #303");
        cseEquipment.setAssetCode("EQ-CSE-303");
        cseEquipment.setCategory("Computing Server");
        cseEquipment.setStatus(EquipmentStatus.AVAILABLE);
        cseEquipment = equipmentRepository.save(cseEquipment);

        eeeEquipment = new Equipment();
        eeeEquipment.setLaboratory(eeeLab);
        eeeEquipment.setName("Tektronix Oscilloscope #100");
        eeeEquipment.setAssetCode("EQ-EEE-100");
        eeeEquipment.setCategory("Measurement");
        eeeEquipment.setStatus(EquipmentStatus.AVAILABLE);
        eeeEquipment = equipmentRepository.save(eeeEquipment);

        Student cseStudent = new Student();
        cseStudent.setUserId(201L);
        cseStudent.setDepartment(cseDept);
        cseStudent.setName("Arun Kumar");
        cseStudent.setEmail("student@smartlab.com");
        cseStudent.setRegisterNumber("717824F301");
        cseStudent.setYearOfStudy(3);
        studentRepository.save(cseStudent);

        Faculty cseFaculty = new Faculty();
        cseFaculty.setUserId(101L);
        cseFaculty.setDepartment(cseDept);
        cseFaculty.setName("Dr. S. Ramanujan");
        cseFaculty.setEmail("faculty@smartlab.com");
        cseFaculty.setEmployeeCode("FAC-CSE-01");
        cseFaculty.setDesignation("Professor");
        facultyRepository.save(cseFaculty);

        Faculty eeeFaculty = new Faculty();
        eeeFaculty.setUserId(104L);
        eeeFaculty.setDepartment(eeeDept);
        eeeFaculty.setName("Dr. Sunita Williams");
        eeeFaculty.setEmail("faculty.eee@kce.ac.in");
        eeeFaculty.setEmployeeCode("FAC-EEE-01");
        eeeFaculty.setDesignation("Professor");
        facultyRepository.save(eeeFaculty);

        tech = new Technician();
        tech.setDepartment(cseDept);
        tech.setName("K. Ramanathan");
        tech.setEmail("tech@kce.ac.in");
        tech.setEmployeeCode("TECH-01");
        tech.setSpecialization("Servers");
        tech = technicianRepository.save(tech);

        cseStudentToken = mintToken(201L, "student@smartlab.com", "Arun Kumar", "STUDENT", cseDept.getId(), "CSE");
        cseFacultyToken = mintToken(101L, "faculty@smartlab.com", "Dr. S. Ramanujan", "FACULTY", cseDept.getId(), "CSE");
        eeeFacultyToken = mintToken(104L, "faculty.eee@kce.ac.in", "Dr. Sunita Williams", "FACULTY", eeeDept.getId(), "EEE");
        adminToken = mintToken(1L, "admin@smartlab.com", "System Admin", "ADMIN", null, null);
    }

    @Test
    void departmentIsolation_andBookingConflict_andLifecycle() throws Exception {
        // ISO-01: CSE student sees only CSE equipment
        mockMvc.perform(get("/api/business/equipments/available-for-student")
                        .header("Authorization", "Bearer " + cseStudentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].assetCode").value("EQ-CSE-303"));

        // ISO-05: Cross-department booking returns 403 Forbidden
        CreateBookingRequest crossDept = new CreateBookingRequest(
                eeeEquipment.getId(), LocalDate.now().plusDays(1),
                LocalTime.of(10, 0), LocalTime.of(12, 0), "Cross dept attempt", false);
        mockMvc.perform(post("/api/business/bookings")
                        .header("Authorization", "Bearer " + cseStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(crossDept)))
                .andExpect(status().isForbidden());

        // TC-F04: Valid CSE booking succeeds as PENDING
        CreateBookingRequest validBooking = new CreateBookingRequest(
                cseEquipment.getId(), LocalDate.now().plusDays(1),
                LocalTime.of(10, 0), LocalTime.of(12, 0), "Capstone neural network training", true);
        String resp = mockMvc.perform(post("/api/business/bookings")
                        .header("Authorization", "Bearer " + cseStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validBooking)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        Long bookingId = objectMapper.readTree(resp).path("data").path("id").asLong();

        // TC-F05: Double booking returns 409 Conflict
        mockMvc.perform(post("/api/business/bookings")
                        .header("Authorization", "Bearer " + cseStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validBooking)))
                .andExpect(status().isConflict());

        // Cross-department faculty cannot approve CSE booking
        mockMvc.perform(post("/api/business/bookings/" + bookingId + "/approve")
                        .header("Authorization", "Bearer " + eeeFacultyToken))
                .andExpect(status().isForbidden());

        // TC-F06 & Issue/Complete lifecycle
        mockMvc.perform(post("/api/business/bookings/" + bookingId + "/approve")
                        .header("Authorization", "Bearer " + cseFacultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        mockMvc.perform(post("/api/business/bookings/" + bookingId + "/issue")
                        .header("Authorization", "Bearer " + cseFacultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_USE"));

        mockMvc.perform(post("/api/business/bookings/" + bookingId + "/complete")
                        .header("Authorization", "Bearer " + cseFacultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));
    }

    @Test
    void faultAndMaintenanceLifecycle_andRbac_andAiScopeGuard() throws Exception {
        // SEC-03: Student token blocked from admin dashboard
        mockMvc.perform(get("/api/business/dashboard/admin")
                        .header("Authorization", "Bearer " + cseStudentToken))
                .andExpect(status().isForbidden());

        // Reject requires mandatory reason
        mockMvc.perform(post("/api/business/bookings/1/reject")
                        .header("Authorization", "Bearer " + cseFacultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RejectBookingRequest(""))))
                .andExpect(status().isBadRequest());

        // TC-F08 / TC-F09: Fault report -> Assign tech -> Resolve
        CreateFaultRequest faultReq = new CreateFaultRequest(
                cseEquipment.getId(), "Power Surge Trip", "Power surge trip during training",
                "Electrical", null, LocalDate.now(), null);
        String faultResp = mockMvc.perform(post("/api/business/faults")
                        .header("Authorization", "Bearer " + cseStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(faultReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("REPORTED"))
                .andExpect(jsonPath("$.data.severity").value("HIGH"))
                .andReturn().getResponse().getContentAsString();
        Long faultId = objectMapper.readTree(faultResp).path("data").path("id").asLong();

        AssignFaultRequest assignReq = new AssignFaultRequest(tech.getId(), com.smartlab.business.entity.enums.FaultSeverity.HIGH, LocalDate.now(), "Inspect PSU");
        mockMvc.perform(post("/api/business/faults/" + faultId + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(assignReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        ResolveFaultRequest resolveReq = new ResolveFaultRequest("Replaced power capacitor");
        mockMvc.perform(post("/api/business/faults/" + faultId + "/resolve")
                        .header("Authorization", "Bearer " + cseFacultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resolveReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"));

        // TC-F11: Out-of-scope chatbot query refused
        ChatRequest outOfScope = new ChatRequest("What is the weather today?", "gemini-1.5-flash", List.of());
        mockMvc.perform(post("/api/business/ai/chat")
                        .header("Authorization", "Bearer " + cseStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(outOfScope)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inScope").value(false));

        // TC-F10: In-scope chatbot query answered with live DB context
        ChatRequest inScope = new ChatRequest("What equipment is available in CSE lab?", "gemini-1.5-flash", List.of());
        mockMvc.perform(post("/api/business/ai/chat")
                        .header("Authorization", "Bearer " + cseStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inScope)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inScope").value(true));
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
        if (deptId != null) {
            builder.claim("departmentId", deptId);
        }
        if (deptCode != null) {
            builder.claim("departmentCode", deptCode);
        }
        return builder.signWith(key).compact();
    }
}
