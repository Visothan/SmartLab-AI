package com.smartlab.business;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartlab.business.dto.BookingDtos.ApproveBookingRequest;
import com.smartlab.business.dto.BookingDtos.BookingDto;
import com.smartlab.business.dto.BookingDtos.CreateBookingRequest;
import com.smartlab.business.dto.BookingDtos.RejectBookingRequest;
import com.smartlab.business.entity.*;
import com.smartlab.business.entity.enums.*;
import com.smartlab.business.exception.SlotConflictException;
import com.smartlab.business.repository.*;
import com.smartlab.business.security.UserPrincipal;
import com.smartlab.business.service.BookingService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookingWorkflowConcurrencyTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private BookingService bookingService;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private LaboratoryRepository laboratoryRepository;
    @Autowired private EquipmentRepository equipmentRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private FacultyRepository facultyRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private FaultReportRepository faultReportRepository;
    @Autowired private MaintenanceRecordRepository maintenanceRecordRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private AuditLogRepository auditLogRepository;

    @Value("${smartlab.jwt.secret}")
    private String jwtSecret;

    private Department cseDept;
    private Department eeeDept;
    private Equipment cseEquip;
    private Equipment eeeEquip;
    private UserPrincipal cseStudent1Principal;
    private UserPrincipal cseStudent2Principal;
    private String cseStudent1Token;
    private String cseStudent2Token;
    private String cseFacultyToken;
    private String eeeFacultyToken;

    @BeforeEach
    void setup() {
        auditLogRepository.deleteAll();
        notificationRepository.deleteAll();
        maintenanceRecordRepository.deleteAll();
        faultReportRepository.deleteAll();
        bookingRepository.deleteAll();
        equipmentRepository.deleteAll();
        facultyRepository.deleteAll();
        studentRepository.deleteAll();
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
        cseLab.setCode("CSE-LAB-1");
        cseLab.setLocation("Block A-301");
        cseLab.setCapacity(30);
        cseLab = laboratoryRepository.save(cseLab);

        Laboratory eeeLab = new Laboratory();
        eeeLab.setDepartment(eeeDept);
        eeeLab.setName("Machines Lab");
        eeeLab.setCode("EEE-LAB-1");
        eeeLab.setLocation("Block D-101");
        eeeLab.setCapacity(25);
        eeeLab = laboratoryRepository.save(eeeLab);

        cseEquip = new Equipment();
        cseEquip.setLaboratory(cseLab);
        cseEquip.setName("Dell PowerEdge Server #303");
        cseEquip.setAssetCode("EQ-CSE-303");
        cseEquip.setCategory("Server");
        cseEquip.setStatus(EquipmentStatus.AVAILABLE);
        cseEquip = equipmentRepository.save(cseEquip);

        eeeEquip = new Equipment();
        eeeEquip.setLaboratory(eeeLab);
        eeeEquip.setName("Oscilloscope #100");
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

        cseStudent1Principal = new UserPrincipal(201L, "student@smartlab.com", "Arun Kumar", "STUDENT", cseDept.getId(), "CSE");
        cseStudent2Principal = new UserPrincipal(202L, "student.cse2@kce.ac.in", "Karthikeyan S", "STUDENT", cseDept.getId(), "CSE");

        cseStudent1Token = mintToken(201L, "student@smartlab.com", "Arun Kumar", "STUDENT", cseDept.getId(), "CSE");
        cseStudent2Token = mintToken(202L, "student.cse2@kce.ac.in", "Karthikeyan S", "STUDENT", cseDept.getId(), "CSE");
        cseFacultyToken = mintToken(101L, "faculty@smartlab.com", "Dr. S. Ramanujan", "FACULTY", cseDept.getId(), "CSE");
        eeeFacultyToken = mintToken(104L, "faculty.eee@kce.ac.in", "Dr. Sunita Williams", "FACULTY", eeeDept.getId(), "EEE");
    }

    @Test
    void simultaneousBookingRequests_onlyOneSucceeds_otherThrowsSlotConflict() throws Exception {
        LocalDate targetDate = LocalDate.now().plusDays(2);
        CreateBookingRequest req1 = new CreateBookingRequest(
                cseEquip.getId(), targetDate, LocalTime.of(10, 0), LocalTime.of(12, 0),
                "Concurrent team 1 neural training", false);
        CreateBookingRequest req2 = new CreateBookingRequest(
                cseEquip.getId(), targetDate, LocalTime.of(11, 0), LocalTime.of(13, 0),
                "Concurrent overlapping team 2 run", false);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CyclicBarrier barrier = new CyclicBarrier(2);

        Callable<Object> task1 = () -> {
            barrier.await(5, TimeUnit.SECONDS);
            return bookingService.createBooking(req1, cseStudent1Principal);
        };
        Callable<Object> task2 = () -> {
            barrier.await(5, TimeUnit.SECONDS);
            try {
                return bookingService.createBooking(req2, cseStudent2Principal);
            } catch (Exception ex) {
                return ex;
            }
        };

        Future<Object> f1 = pool.submit(() -> {
            try {
                return task1.call();
            } catch (Exception ex) {
                return ex;
            }
        });
        Future<Object> f2 = pool.submit(task2);

        Object r1 = f1.get(15, TimeUnit.SECONDS);
        Object r2 = f2.get(15, TimeUnit.SECONDS);
        pool.shutdown();

        List<Object> results = List.of(r1, r2);
        long successes = results.stream().filter(BookingDto.class::isInstance).count();
        long conflicts = results.stream().filter(SlotConflictException.class::isInstance).count();

        assertThat(successes).isEqualTo(1L);
        assertThat(conflicts).isEqualTo(1L);
        assertThat(bookingRepository.count()).isEqualTo(1L);
    }

    @Test
    void fullWorkflow_notifications_auditTrail_rejection_cancellation_andHolds() throws Exception {
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        // 1. Cross-department booking returns 403 Forbidden
        CreateBookingRequest crossDept = new CreateBookingRequest(
                eeeEquip.getId(), tomorrow, LocalTime.of(9, 0), LocalTime.of(11, 0),
                "Cross-dept test", false);
        mockMvc.perform(post("/api/business/bookings")
                        .header("Authorization", "Bearer " + cseStudent1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(crossDept)))
                .andExpect(status().isForbidden());

        // 2. Start time >= end time rejected
        CreateBookingRequest badTime = new CreateBookingRequest(
                cseEquip.getId(), tomorrow, LocalTime.of(12, 0), LocalTime.of(10, 0),
                "Invalid slot order", false);
        mockMvc.perform(post("/api/business/bookings")
                        .header("Authorization", "Bearer " + cseStudent1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badTime)))
                .andExpect(status().isBadRequest());

        // 3. Submit -> Approve -> Issue -> Complete with notifications & audit trail
        CreateBookingRequest valid = new CreateBookingRequest(
                cseEquip.getId(), tomorrow, LocalTime.of(9, 0), LocalTime.of(11, 0),
                "Deep learning capstone training", true);
        String createJson = mockMvc.perform(post("/api/business/bookings")
                        .header("Authorization", "Bearer " + cseStudent1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(valid)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        Long bookingId = objectMapper.readTree(createJson).path("data").path("id").asLong();

        // Student + CSE faculty both received notifications on submission
        assertThat(notificationRepository.countByUserIdAndReadFalse(201L)).isEqualTo(1L);
        assertThat(notificationRepository.countByUserIdAndReadFalse(101L)).isEqualTo(1L);

        // Cross-department faculty cannot approve
        mockMvc.perform(post("/api/business/bookings/" + bookingId + "/approve")
                        .header("Authorization", "Bearer " + eeeFacultyToken))
                .andExpect(status().isForbidden());

        // Approve
        mockMvc.perform(post("/api/business/bookings/" + bookingId + "/approve")
                        .header("Authorization", "Bearer " + cseFacultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ApproveBookingRequest("Proceed to lab"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"))
                .andExpect(jsonPath("$.data.facultyRemarks").value("Proceed to lab"));

        // Issue -> IN_USE
        mockMvc.perform(post("/api/business/bookings/" + bookingId + "/issue")
                        .header("Authorization", "Bearer " + cseFacultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_USE"));

        // Complete -> COMPLETED & equipment restored to AVAILABLE
        mockMvc.perform(post("/api/business/bookings/" + bookingId + "/complete")
                        .header("Authorization", "Bearer " + cseFacultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        // 4 notifications for student (submitted, approved, issued, completed)
        assertThat(notificationRepository.countByUserIdAndReadFalse(201L)).isEqualTo(4L);

        // Full audit trail contains 4 entries for this booking
        mockMvc.perform(get("/api/business/bookings/" + bookingId + "/audit")
                        .header("Authorization", "Bearer " + cseStudent1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(4));

        // 4. Alternative path: PENDING -> CANCELLED notifies student & frees slot
        CreateBookingRequest slot2 = new CreateBookingRequest(
                cseEquip.getId(), tomorrow, LocalTime.of(14, 0), LocalTime.of(16, 0),
                "Afternoon run", false);
        String cancelJson = mockMvc.perform(post("/api/business/bookings")
                        .header("Authorization", "Bearer " + cseStudent1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(slot2)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long cancelId = objectMapper.readTree(cancelJson).path("data").path("id").asLong();

        mockMvc.perform(post("/api/business/bookings/" + cancelId + "/cancel")
                        .header("Authorization", "Bearer " + cseStudent1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        // Freed slot can now be booked by student 2, then rejected with mandatory reason
        String slot2Rebooked = mockMvc.perform(post("/api/business/bookings")
                        .header("Authorization", "Bearer " + cseStudent2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(slot2)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long rejectId = objectMapper.readTree(slot2Rebooked).path("data").path("id").asLong();

        mockMvc.perform(post("/api/business/bookings/" + rejectId + "/reject")
                        .header("Authorization", "Bearer " + cseFacultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RejectBookingRequest(""))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/business/bookings/" + rejectId + "/reject")
                        .header("Authorization", "Bearer " + cseFacultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RejectBookingRequest("Lab reserved for university exam"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REJECTED"))
                .andExpect(jsonPath("$.data.rejectionReason").value("Lab reserved for university exam"));

        assertThat(notificationRepository.findByUserIdOrderByCreatedAtDesc(202L, Pageable.unpaged()).getTotalElements())
                .isEqualTo(2L);

        // 5. Maintenance hold blocks booking even if equipment status is AVAILABLE
        MaintenanceRecord hold = new MaintenanceRecord();
        hold.setEquipment(cseEquip);
        hold.setMaintenanceType(MaintenanceType.PREVENTIVE);
        hold.setScheduledDate(tomorrow);
        hold.setDescription("Scheduled firmware upgrade");
        hold.setStatus(MaintenanceStatus.SCHEDULED);
        maintenanceRecordRepository.save(hold);

        CreateBookingRequest blockedByHold = new CreateBookingRequest(
                cseEquip.getId(), tomorrow, LocalTime.of(16, 30), LocalTime.of(17, 30),
                "Late slot", false);
        mockMvc.perform(post("/api/business/bookings")
                        .header("Authorization", "Bearer " + cseStudent1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(blockedByHold)))
                .andExpect(status().isBadRequest());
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
