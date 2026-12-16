package com.smartlab.business;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartlab.business.dto.BookingDtos.CreateBookingRequest;
import com.smartlab.business.dto.FaultMaintenanceDtos.AssignFaultRequest;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SmartLabSecurityTests {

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
    private Booking cseBooking;
    private Technician tech;

    private String cseStudentToken;
    private String cseStudent2Token;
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
        cseLab.setName("AI Lab");
        cseLab.setCode("CSE-LAB-01");
        cseLab.setLocation("Block A-301");
        cseLab.setCapacity(30);
        cseLab = laboratoryRepository.save(cseLab);

        Laboratory eeeLab = new Laboratory();
        eeeLab.setDepartment(eeeDept);
        eeeLab.setName("Machines Lab");
        eeeLab.setCode("EEE-LAB-01");
        eeeLab.setLocation("Block D-101");
        eeeLab.setCapacity(25);
        eeeLab = laboratoryRepository.save(eeeLab);

        cseEquipment = new Equipment();
        cseEquipment.setLaboratory(cseLab);
        cseEquipment.setName("Dell PowerEdge Server #303");
        cseEquipment.setAssetCode("EQ-CSE-303");
        cseEquipment.setCategory("Server");
        cseEquipment.setStatus(EquipmentStatus.AVAILABLE);
        cseEquipment = equipmentRepository.save(cseEquipment);

        eeeEquipment = new Equipment();
        eeeEquipment.setLaboratory(eeeLab);
        eeeEquipment.setName("Tektronix Oscilloscope #100");
        eeeEquipment.setAssetCode("EQ-EEE-100");
        eeeEquipment.setCategory("Measurement");
        eeeEquipment.setStatus(EquipmentStatus.AVAILABLE);
        eeeEquipment = equipmentRepository.save(eeeEquipment);

        Student s1 = new Student();
        s1.setUserId(201L);
        s1.setDepartment(cseDept);
        s1.setName("Arun Kumar");
        s1.setEmail("student@smartlab.com");
        s1.setRegisterNumber("717824F301");
        s1.setYearOfStudy(3);
        s1 = studentRepository.save(s1);

        Student s2 = new Student();
        s2.setUserId(202L);
        s2.setDepartment(cseDept);
        s2.setName("Karthikeyan S");
        s2.setEmail("student.cse2@kce.ac.in");
        s2.setRegisterNumber("22CS105");
        s2.setYearOfStudy(4);
        studentRepository.save(s2);

        Faculty f1 = new Faculty();
        f1.setUserId(101L);
        f1.setDepartment(cseDept);
        f1.setName("Dr. S. Ramanujan");
        f1.setEmail("faculty@smartlab.com");
        f1.setEmployeeCode("FAC-CSE-01");
        f1.setDesignation("Professor");
        facultyRepository.save(f1);

        Faculty f2 = new Faculty();
        f2.setUserId(104L);
        f2.setDepartment(eeeDept);
        f2.setName("Dr. Sunita Williams");
        f2.setEmail("faculty.eee@kce.ac.in");
        f2.setEmployeeCode("FAC-EEE-01");
        f2.setDesignation("Professor");
        facultyRepository.save(f2);

        tech = new Technician();
        tech.setDepartment(cseDept);
        tech.setName("K. Ramanathan");
        tech.setEmail("tech@kce.ac.in");
        tech.setEmployeeCode("TECH-01");
        tech.setSpecialization("Servers");
        tech = technicianRepository.save(tech);

        cseBooking = new Booking();
        cseBooking.setStudent(s1);
        cseBooking.setEquipment(cseEquipment);
        cseBooking.setBookingDate(LocalDate.now().plusDays(1));
        cseBooking.setStartTime(LocalTime.of(10, 0));
        cseBooking.setEndTime(LocalTime.of(12, 0));
        cseBooking.setStatus(BookingStatus.PENDING);
        cseBooking.setPurpose("Neural net training");
        cseBooking.setQrPassCode("SL-PASS-SEC01");
        cseBooking = bookingRepository.save(cseBooking);

        cseStudentToken = mintToken(201L, "student@smartlab.com", "Arun Kumar", "STUDENT", cseDept.getId(), "CSE");
        cseStudent2Token = mintToken(202L, "student.cse2@kce.ac.in", "Karthikeyan S", "STUDENT", cseDept.getId(), "CSE");
        cseFacultyToken = mintToken(101L, "faculty@smartlab.com", "Dr. S. Ramanujan", "FACULTY", cseDept.getId(), "CSE");
        eeeFacultyToken = mintToken(104L, "faculty.eee@kce.ac.in", "Dr. Sunita Williams", "FACULTY", eeeDept.getId(), "EEE");
        adminToken = mintToken(1L, "admin@smartlab.com", "System Admin", "ADMIN", null, null);
    }

    @Test
    void test5_missingJwt_returns401() throws Exception {
        mockMvc.perform(get("/api/business/students/all"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/business/bookings/my-bookings"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void test6_tamperedJwt_returns401() throws Exception {
        String tampered = cseStudentToken.substring(0, cseStudentToken.length() - 6) + "XXXXXX";
        mockMvc.perform(get("/api/business/equipments/available-for-student")
                        .header("Authorization", "Bearer " + tampered))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void test7_studentAccessingAdminApi_returns403() throws Exception {
        mockMvc.perform(get("/api/business/dashboard/admin")
                        .header("Authorization", "Bearer " + cseStudentToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/business/students/all")
                        .header("Authorization", "Bearer " + cseStudentToken))
                .andExpect(status().isForbidden());

        AssignFaultRequest assign = new AssignFaultRequest(tech.getId(), FaultSeverity.HIGH, LocalDate.now(), "Repair");
        mockMvc.perform(post("/api/business/faults/1/assign")
                        .header("Authorization", "Bearer " + cseStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(assign)))
                .andExpect(status().isForbidden());
    }

    @Test
    void test8_studentAccessingAnotherDepartmentsEquipment_returns403() throws Exception {
        // Direct equipment GET across departments -> 403
        mockMvc.perform(get("/api/business/equipments/" + eeeEquipment.getId())
                        .header("Authorization", "Bearer " + cseStudentToken))
                .andExpect(status().isForbidden());

        // Cross-department booking POST -> 403
        CreateBookingRequest crossDeptBooking = new CreateBookingRequest(
                eeeEquipment.getId(), LocalDate.now().plusDays(2),
                LocalTime.of(10, 0), LocalTime.of(12, 0), "Unauthorized cross-dept booking", false);
        mockMvc.perform(post("/api/business/bookings")
                        .header("Authorization", "Bearer " + cseStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(crossDeptBooking)))
                .andExpect(status().isForbidden());

        // Catalog endpoint only leaks CSE equipment
        mockMvc.perform(get("/api/business/equipments/available-for-student")
                        .header("Authorization", "Bearer " + cseStudentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].departmentCode").value("CSE"));
    }

    @Test
    void test9_facultyAccessingAnotherDepartmentsReviewQueue_returns403() throws Exception {
        // CSE faculty requesting EEE review queue explicitly -> 403
        mockMvc.perform(get("/api/business/bookings/my-review-queue")
                        .param("departmentId", String.valueOf(eeeDept.getId()))
                        .header("Authorization", "Bearer " + cseFacultyToken))
                .andExpect(status().isForbidden());

        // EEE faculty attempting to approve CSE booking -> 403
        mockMvc.perform(post("/api/business/bookings/" + cseBooking.getId() + "/approve")
                        .header("Authorization", "Bearer " + eeeFacultyToken))
                .andExpect(status().isForbidden());

        // CSE faculty accessing own queue -> 200 OK
        mockMvc.perform(get("/api/business/bookings/my-review-queue")
                        .header("Authorization", "Bearer " + cseFacultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));
    }

    @Test
    void idorProtection_studentCannotViewOrCancelAnotherStudentsBooking() throws Exception {
        mockMvc.perform(get("/api/business/bookings/" + cseBooking.getId())
                        .header("Authorization", "Bearer " + cseStudent2Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/business/bookings/" + cseBooking.getId() + "/cancel")
                        .header("Authorization", "Bearer " + cseStudent2Token))
                .andExpect(status().isForbidden());

        // Admin still retains global oversight
        mockMvc.perform(get("/api/business/dashboard/admin")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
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
