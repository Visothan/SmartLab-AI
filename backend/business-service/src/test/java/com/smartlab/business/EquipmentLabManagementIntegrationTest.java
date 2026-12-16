package com.smartlab.business;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartlab.business.dto.BookingDtos.CreateBookingRequest;
import com.smartlab.business.dto.DepartmentDtos.DepartmentRequest;
import com.smartlab.business.dto.DepartmentDtos.UpdateHodRequest;
import com.smartlab.business.dto.EquipmentDtos.EquipmentRequest;
import com.smartlab.business.dto.EquipmentDtos.UpdateEquipmentStatusRequest;
import com.smartlab.business.dto.LaboratoryDtos.LaboratoryRequest;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Date;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EquipmentLabManagementIntegrationTest {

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
    private Laboratory cseLab;
    private Equipment cseEquip;
    private Equipment cseFaultyEquip;
    private Equipment eeeEquip;
    private String adminToken;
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

        cseDept = new Department();
        cseDept.setName("Computer Science and Engineering");
        cseDept.setCode("CSE");
        cseDept.setHodName("Dr. S. Ramanujan");
        cseDept.setStatus(RecordStatus.ACTIVE);
        cseDept = departmentRepository.save(cseDept);

        eeeDept = new Department();
        eeeDept.setName("Electrical and Electronics Engineering");
        eeeDept.setCode("EEE");
        eeeDept.setHodName("Dr. Sunita Williams");
        eeeDept.setStatus(RecordStatus.ACTIVE);
        eeeDept = departmentRepository.save(eeeDept);

        cseLab = new Laboratory();
        cseLab.setDepartment(cseDept);
        cseLab.setName("AI & Deep Learning Lab");
        cseLab.setCode("CSE-LAB-01");
        cseLab.setLocation("Block A-301");
        cseLab.setCapacity(40);
        cseLab.setStatus(RecordStatus.ACTIVE);
        cseLab = laboratoryRepository.save(cseLab);

        Laboratory eeeLab = new Laboratory();
        eeeLab.setDepartment(eeeDept);
        eeeLab.setName("Machines Lab");
        eeeLab.setCode("EEE-LAB-01");
        eeeLab.setLocation("Block D-101");
        eeeLab.setCapacity(25);
        eeeLab.setStatus(RecordStatus.ACTIVE);
        eeeLab = laboratoryRepository.save(eeeLab);

        cseEquip = new Equipment();
        cseEquip.setLaboratory(cseLab);
        cseEquip.setName("Dell PowerEdge Server #303");
        cseEquip.setAssetCode("EQ-CSE-303");
        cseEquip.setCategory("Computing Server");
        cseEquip.setManufacturer("Dell EMC");
        cseEquip.setModelNumber("R750xa");
        cseEquip.setSerialNumber("SN-303");
        cseEquip.setLocation("Rack A1");
        cseEquip.setWarrantyDetails("3-Year ProSupport Plus");
        cseEquip.setWarrantyExpiryDate(LocalDate.of(2028, 6, 15));
        cseEquip.setStatus(EquipmentStatus.AVAILABLE);
        cseEquip = equipmentRepository.save(cseEquip);

        cseFaultyEquip = new Equipment();
        cseFaultyEquip.setLaboratory(cseLab);
        cseFaultyEquip.setName("GPU Node #305");
        cseFaultyEquip.setAssetCode("EQ-CSE-305");
        cseFaultyEquip.setCategory("Computing Server");
        cseFaultyEquip.setStatus(EquipmentStatus.FAULTY);
        cseFaultyEquip = equipmentRepository.save(cseFaultyEquip);

        eeeEquip = new Equipment();
        eeeEquip.setLaboratory(eeeLab);
        eeeEquip.setName("Tektronix Oscilloscope");
        eeeEquip.setAssetCode("EQ-EEE-100");
        eeeEquip.setCategory("Measurement");
        eeeEquip.setStatus(EquipmentStatus.AVAILABLE);
        eeeEquip = equipmentRepository.save(eeeEquip);

        Student s1 = new Student();
        s1.setUserId(201L);
        s1.setDepartment(cseDept);
        s1.setName("Arun Kumar");
        s1.setEmail("student@smartlab.com");
        s1.setRegisterNumber("717824F301");
        s1.setYearOfStudy(3);
        studentRepository.save(s1);

        FaultReport fr = new FaultReport();
        fr.setEquipment(cseEquip);
        fr.setReportedByUserId(201L);
        fr.setReporterName("Arun Kumar");
        fr.setReporterRole("STUDENT");
        fr.setTitle("Cooling Fan Noise");
        fr.setDescription("Fan noise spike");
        fr.setCategory("Mechanical");
        fr.setSeverity(FaultSeverity.LOW);
        fr.setReportedDate(LocalDate.now());
        fr.setStatus(FaultStatus.RESOLVED);
        faultReportRepository.save(fr);

        MaintenanceRecord mr = new MaintenanceRecord();
        mr.setEquipment(cseEquip);
        mr.setMaintenanceType(MaintenanceType.PREVENTIVE);
        mr.setScheduledDate(LocalDate.now());
        mr.setDescription("Quarterly dust cleaning");
        mr.setStatus(MaintenanceStatus.COMPLETED);
        maintenanceRecordRepository.save(mr);

        adminToken = mintToken(1L, "admin@smartlab.com", "System Admin", "ADMIN", null, null);
        cseStudentToken = mintToken(201L, "student@smartlab.com", "Arun Kumar", "STUDENT", cseDept.getId(), "CSE");
    }

    @Test
    void departmentCrud_stats_andSafeDeletion() throws Exception {
        // Create new department AI_DS
        DepartmentRequest createReq = new DepartmentRequest(
                "Artificial Intelligence and Data Science", "AIDS", "Dr. K. Meena", "AI & DS labs", RecordStatus.ACTIVE);
        String createdJson = mockMvc.perform(post("/api/business/departments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("AIDS"))
                .andReturn().getResponse().getContentAsString();
        Long aidsId = objectMapper.readTree(createdJson).path("data").path("id").asLong();

        // Search departments
        mockMvc.perform(get("/api/business/departments/all")
                        .param("search", "Artificial")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));

        // Edit & Assign HOD
        DepartmentRequest updateReq = new DepartmentRequest(
                "AI & Data Science Engineering", "AIDS", "Dr. K. Meena", "Updated description", RecordStatus.ACTIVE);
        mockMvc.perform(put("/api/business/departments/" + aidsId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("AI & Data Science Engineering"));

        mockMvc.perform(patch("/api/business/departments/" + aidsId + "/hod")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateHodRequest("Dr. R. Subramanian"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hodName").value("Dr. R. Subramanian"));

        // Department stats for CSE
        mockMvc.perform(get("/api/business/departments/" + cseDept.getId() + "/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalLabs").value(1))
                .andExpect(jsonPath("$.data.totalEquipment").value(2))
                .andExpect(jsonPath("$.data.availableEquipment").value(1))
                .andExpect(jsonPath("$.data.faultyEquipment").value(1));

        // Cannot delete non-empty CSE department
        mockMvc.perform(delete("/api/business/departments/" + cseDept.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // Safe deactivate & delete empty AIDS department
        mockMvc.perform(patch("/api/business/departments/" + aidsId + "/status")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("INACTIVE"));

        mockMvc.perform(delete("/api/business/departments/" + aidsId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void laboratoryCrud_toggleStatus_andViewEquipment() throws Exception {
        LaboratoryRequest labReq = new LaboratoryRequest(
                cseDept.getId(), "Cloud Sandbox Lab", "CSE-LAB-99", "Block A-405", 35, "Cloud rigs", RecordStatus.ACTIVE);
        String resp = mockMvc.perform(post("/api/business/laboratories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(labReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("CSE-LAB-99"))
                .andReturn().getResponse().getContentAsString();
        Long newLabId = objectMapper.readTree(resp).path("data").path("id").asLong();

        // Edit & reassign department
        LaboratoryRequest editReq = new LaboratoryRequest(
                cseDept.getId(), "Cloud Sandbox Lab v2", "CSE-LAB-99", "Block A-406", 50, "Updated", RecordStatus.ACTIVE);
        mockMvc.perform(put("/api/business/laboratories/" + newLabId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(editReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.capacity").value(50));

        mockMvc.perform(patch("/api/business/laboratories/" + newLabId + "/department")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("departmentId", eeeDept.getId()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.departmentCode").value("EEE"));

        // Toggle status
        mockMvc.perform(patch("/api/business/laboratories/" + newLabId + "/status")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("INACTIVE"));

        // View equipment in CSE lab
        mockMvc.perform(get("/api/business/laboratories/" + cseLab.getId() + "/equipment")
                        .header("Authorization", "Bearer " + cseStudentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(2));

        // Delete empty lab succeeds; non-empty cseLab fails safely
        mockMvc.perform(delete("/api/business/laboratories/" + newLabId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/business/laboratories/" + cseLab.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void equipmentCrud_autoAssetId_filters_histories_andStudentRules() throws Exception {
        // Create equipment with blank assetCode -> auto-generated EQ-CSE-XXXXXX
        EquipmentRequest createReq = new EquipmentRequest(
                cseLab.getId(), "NVIDIA DGX Workstation", "", "SN-DGX-900",
                "AI Compute", "NVIDIA", "DGX Station A100", "AI Bay 2", 1,
                null, "4x A100 GPUs", LocalDate.of(2025, 1, 10),
                "5-Year Enterprise Support", LocalDate.of(2030, 1, 10), EquipmentStatus.AVAILABLE);

        String resp = mockMvc.perform(post("/api/business/equipments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.assetCode").value(containsString("EQ-CSE-")))
                .andExpect(jsonPath("$.data.warrantyDetails").value("5-Year Enterprise Support"))
                .andReturn().getResponse().getContentAsString();
        Long newEquipId = objectMapper.readTree(resp).path("data").path("id").asLong();

        // Update status -> UNDER_MAINTENANCE
        mockMvc.perform(patch("/api/business/equipments/" + newEquipId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateEquipmentStatusRequest(EquipmentStatus.UNDER_MAINTENANCE))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("UNDER_MAINTENANCE"));

        // Student cannot book FAULTY or UNDER_MAINTENANCE equipment
        CreateBookingRequest faultyBooking = new CreateBookingRequest(
                cseFaultyEquip.getId(), LocalDate.now().plusDays(1),
                LocalTime.of(10, 0), LocalTime.of(11, 0), "Attempt on faulty rig", false);
        mockMvc.perform(post("/api/business/bookings")
                        .header("Authorization", "Bearer " + cseStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(faultyBooking)))
                .andExpect(status().isBadRequest());

        CreateBookingRequest maintBooking = new CreateBookingRequest(
                newEquipId, LocalDate.now().plusDays(1),
                LocalTime.of(10, 0), LocalTime.of(11, 0), "Attempt on maintenance rig", false);
        mockMvc.perform(post("/api/business/bookings")
                        .header("Authorization", "Bearer " + cseStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(maintBooking)))
                .andExpect(status().isBadRequest());

        // Admin filters by department, lab, status, search
        mockMvc.perform(get("/api/business/equipments/all")
                        .param("departmentId", String.valueOf(cseDept.getId()))
                        .param("labId", String.valueOf(cseLab.getId()))
                        .param("status", "UNDER_MAINTENANCE")
                        .param("search", "DGX")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));

        // Equipment histories (fault & maintenance)
        mockMvc.perform(get("/api/business/equipments/" + cseEquip.getId() + "/faults")
                        .header("Authorization", "Bearer " + cseStudentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));

        mockMvc.perform(get("/api/business/equipments/" + cseEquip.getId() + "/maintenance")
                        .header("Authorization", "Bearer " + cseStudentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));

        mockMvc.perform(get("/api/business/equipments/" + cseEquip.getId() + "/bookings")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void csvImportAndExport_studentsFacultyEquipment_validatesAndReportsRowErrors() throws Exception {
        String studentCsv = """
                name,email,registerNumber,departmentCode,yearOfStudy,section,phone
                Meera Krishnan,meera@kce.ac.in,717824F399,CSE,3,A,+919876543210
                Bad Email,not-an-email,717824F400,CSE,3,A,
                Bad Dept,baddept@kce.ac.in,717824F401,UNKNOWN,2,B,
                """;
        MockMultipartFile studentFile = new MockMultipartFile(
                "file", "students.csv", "text/csv", studentCsv.getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/business/students/import-csv")
                        .file(studentFile)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalRows").value(3))
                .andExpect(jsonPath("$.data.successCount").value(1))
                .andExpect(jsonPath("$.data.failedCount").value(2))
                .andExpect(jsonPath("$.data.errors.length()").value(2));

        String facultyCsv = """
                name,email,employeeCode,departmentCode,designation,assignedLabCode,phone
                Dr. Priya Nair,priya.nair@kce.ac.in,FAC-CSE-99,CSE,Assistant Professor,CSE-LAB-01,+919842200999
                Wrong Lab Dept,badfac@kce.ac.in,FAC-EEE-99,EEE,Professor,CSE-LAB-01,
                """;
        MockMultipartFile facultyFile = new MockMultipartFile(
                "file", "faculty.csv", "text/csv", facultyCsv.getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/business/faculty/import-csv")
                        .file(facultyFile)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalRows").value(2))
                .andExpect(jsonPath("$.data.successCount").value(1))
                .andExpect(jsonPath("$.data.failedCount").value(1));

        String equipmentCsv = """
                name,assetCode,category,labCode,manufacturer,modelNumber,serialNumber,location,quantity,purchaseDate,warrantyDetails,warrantyExpiryDate,status
                Lenovo ThinkSystem,,Computing Server,CSE-LAB-01,Lenovo,SR650,SN-LEN-01,Rack B2,2,2025-02-01,3yr Onsite,2028-02-01,AVAILABLE
                Broken Row,EQ-CSE-303,Server,NO-SUCH-LAB,Dell,R750,,Rack A,1,2025-02-01,,,AVAILABLE
                """;
        MockMultipartFile equipFile = new MockMultipartFile(
                "file", "equipment.csv", "text/csv", equipmentCsv.getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/business/equipments/import-csv")
                        .file(equipFile)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalRows").value(2))
                .andExpect(jsonPath("$.data.successCount").value(1))
                .andExpect(jsonPath("$.data.failedCount").value(1));

        // Verify CSV Exports
        mockMvc.perform(get("/api/business/students/export-csv")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("meera@kce.ac.in")));

        mockMvc.perform(get("/api/business/faculty/export-csv")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("priya.nair@kce.ac.in")));

        mockMvc.perform(get("/api/business/equipments/export-csv")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lenovo ThinkSystem")));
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
