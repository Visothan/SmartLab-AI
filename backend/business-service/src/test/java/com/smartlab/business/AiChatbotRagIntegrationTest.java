package com.smartlab.business;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartlab.business.dto.DashboardAiDtos.ChatRequest;
import com.smartlab.business.entity.*;
import com.smartlab.business.entity.enums.*;
import com.smartlab.business.repository.*;
import com.smartlab.business.service.AiService;
import com.smartlab.business.service.GeminiService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AiChatbotRagIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private LaboratoryRepository laboratoryRepository;
    @Autowired private EquipmentRepository equipmentRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private FaultReportRepository faultReportRepository;
    @Autowired private MaintenanceRecordRepository maintenanceRecordRepository;
    @Autowired private FacultyRepository facultyRepository;
    @Autowired private TechnicianRepository technicianRepository;

    @SpyBean private GeminiService geminiService;

    @Value("${smartlab.jwt.secret}")
    private String jwtSecret;

    private String cseStudentToken;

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

        Department cseDept = new Department();
        cseDept.setName("Computer Science and Engineering");
        cseDept.setCode("CSE");
        cseDept.setHodName("Dr. S. Ramanujan");
        cseDept.setStatus(RecordStatus.ACTIVE);
        cseDept = departmentRepository.save(cseDept);

        Department eeeDept = new Department();
        eeeDept.setName("Electrical and Electronics Engineering");
        eeeDept.setCode("EEE");
        eeeDept.setHodName("Dr. Sunita Williams");
        eeeDept.setStatus(RecordStatus.ACTIVE);
        eeeDept = departmentRepository.save(eeeDept);

        Laboratory cseLab = new Laboratory();
        cseLab.setDepartment(cseDept);
        cseLab.setName("AI & Deep Learning Lab");
        cseLab.setCode("CSE-LAB-01");
        cseLab.setLocation("Block A - Room 301");
        cseLab.setCapacity(40);
        cseLab.setStatus(RecordStatus.ACTIVE);
        cseLab = laboratoryRepository.save(cseLab);

        Laboratory eeeLab = new Laboratory();
        eeeLab.setDepartment(eeeDept);
        eeeLab.setName("High Voltage Machines Lab");
        eeeLab.setCode("EEE-LAB-01");
        eeeLab.setLocation("Block D - Room 101");
        eeeLab.setCapacity(25);
        eeeLab.setStatus(RecordStatus.ACTIVE);
        eeeLab = laboratoryRepository.save(eeeLab);

        Equipment cseServer = new Equipment();
        cseServer.setLaboratory(cseLab);
        cseServer.setName("Dell PowerEdge Server #303");
        cseServer.setAssetCode("EQ-CSE-303");
        cseServer.setCategory("Computing Server");
        cseServer.setLocation("Block A - Room 301");
        cseServer.setStatus(EquipmentStatus.AVAILABLE);
        cseServer = equipmentRepository.save(cseServer);

        Equipment cseSwitch = new Equipment();
        cseSwitch.setLaboratory(cseLab);
        cseSwitch.setName("Cisco Catalyst Core Switch #304");
        cseSwitch.setAssetCode("EQ-CSE-304");
        cseSwitch.setCategory("Networking");
        cseSwitch.setLocation("Block A - Room 301");
        cseSwitch.setStatus(EquipmentStatus.UNDER_MAINTENANCE);
        cseSwitch = equipmentRepository.save(cseSwitch);

        Equipment eeeScope = new Equipment();
        eeeScope.setLaboratory(eeeLab);
        eeeScope.setName("Secret EEE Oscilloscope #999");
        eeeScope.setAssetCode("EQ-EEE-999");
        eeeScope.setCategory("Measurement");
        eeeScope.setStatus(EquipmentStatus.AVAILABLE);
        equipmentRepository.save(eeeScope);

        Student student = new Student();
        student.setUserId(201L);
        student.setDepartment(cseDept);
        student.setName("Arun Kumar");
        student.setEmail("student@smartlab.com");
        student.setRegisterNumber("717824F301");
        student.setYearOfStudy(3);
        student = studentRepository.save(student);

        Booking pending = new Booking();
        pending.setStudent(student);
        pending.setEquipment(cseServer);
        pending.setBookingDate(LocalDate.now().plusDays(1));
        pending.setStartTime(LocalTime.of(10, 0));
        pending.setEndTime(LocalTime.of(12, 0));
        pending.setStatus(BookingStatus.PENDING);
        pending.setPurpose("Neural network capstone training");
        pending.setQrPassCode("SL-RAG-101");
        bookingRepository.save(pending);

        MaintenanceRecord maint = new MaintenanceRecord();
        maint.setEquipment(cseSwitch);
        maint.setMaintenanceType(MaintenanceType.CALIBRATION);
        maint.setPriority(FaultSeverity.MEDIUM);
        maint.setScheduledDate(LocalDate.now().plusDays(2));
        maint.setDescription("Scheduled VLAN firmware calibration");
        maint.setStatus(MaintenanceStatus.SCHEDULED);
        maintenanceRecordRepository.save(maint);

        cseStudentToken = mintToken(201L, "student@smartlab.com", "Arun Kumar", "STUDENT", cseDept.getId(), "CSE");
    }

    @Test
    void ragChatbot_answersEquipmentBookingLocationMaintenance_withLiveDbContextOnly() throws Exception {
        // 1. Equipment availability question -> uses live CSE DB context & never exposes EEE
        mockMvc.perform(post("/api/business/ai/chat")
                        .header("Authorization", "Bearer " + cseStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ChatRequest("What equipment is available in my lab?", "gemini-1.5-flash", List.of()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inScope").value(true))
                .andExpect(jsonPath("$.response").value(containsString("Dell PowerEdge Server #303")))
                .andExpect(jsonPath("$.response").value(not(containsString("Secret EEE Oscilloscope #999"))));

        // Verify Gemini received ONLY CSE context (and zero EEE records)
        ArgumentCaptor<String> sysPromptCaptor = ArgumentCaptor.forClass(String.class);
        verify(geminiService, atLeastOnce()).generateResponse(sysPromptCaptor.capture(), anyString(), any());
        assertThat(sysPromptCaptor.getValue()).contains("Dell PowerEdge Server #303");
        assertThat(sysPromptCaptor.getValue()).doesNotContain("Secret EEE Oscilloscope #999");

        // 2. Booking status question
        mockMvc.perform(post("/api/business/ai/chat")
                        .header("Authorization", "Bearer " + cseStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ChatRequest("What is my pending booking status?", "gemini-1.5-flash", List.of()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inScope").value(true))
                .andExpect(jsonPath("$.response").value(containsString("PENDING")))
                .andExpect(jsonPath("$.response").value(containsString("Dell PowerEdge Server #303")));

        // 3. Laboratory location question
        mockMvc.perform(post("/api/business/ai/chat")
                        .header("Authorization", "Bearer " + cseStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ChatRequest("Where is the AI & Deep Learning Lab location?", "gemini-1.5-flash", List.of()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inScope").value(true))
                .andExpect(jsonPath("$.response").value(containsString("Block A - Room 301")));

        // 4. Maintenance question
        mockMvc.perform(post("/api/business/ai/chat")
                        .header("Authorization", "Bearer " + cseStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ChatRequest("Are there any scheduled maintenance tasks?", "gemini-1.5-flash", List.of()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inScope").value(true))
                .andExpect(jsonPath("$.response").value(containsString("Cisco Catalyst Core Switch #304")));
    }

    @Test
    void scopeGuardAndCrossDeptGuard_rejectWithoutCallingGemini() throws Exception {
        // 5. Out-of-domain queries refused before calling Gemini
        for (String offTopic : List.of(
                "What is the weather forecast today?",
                "Write python code to sort an array",
                "Who won the cricket match and latest movie news?")) {
            mockMvc.perform(post("/api/business/ai/chat")
                            .header("Authorization", "Bearer " + cseStudentToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new ChatRequest(offTopic, "gemini-1.5-flash", List.of()))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.inScope").value(false))
                    .andExpect(jsonPath("$.response").value(AiService.OUT_OF_SCOPE_MSG));
        }

        // 6. Cross-department information request rejected before calling Gemini
        mockMvc.perform(post("/api/business/ai/chat")
                        .header("Authorization", "Bearer " + cseStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ChatRequest("What equipment is available in EEE lab?", "gemini-1.5-flash", List.of()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inScope").value(false))
                .andExpect(jsonPath("$.response").value(containsString("Access denied")))
                .andExpect(jsonPath("$.response").value(not(containsString("Secret EEE Oscilloscope #999"))));

        verify(geminiService, never()).generateResponse(anyString(), anyString(), any());
    }

    private String mintToken(Long userId, String email, String name, String role, Long deptId, String deptCode) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
        return Jwts.builder()
                .subject(email)
                .claim("userId", userId)
                .claim("name", name)
                .claim("email", email)
                .claim("role", role)
                .claim("departmentId", deptId)
                .claim("departmentCode", deptCode)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600_000))
                .signWith(key)
                .compact();
    }
}
