package com.smartlab.business;

import com.smartlab.business.entity.*;
import com.smartlab.business.entity.enums.*;
import com.smartlab.business.repository.*;
import com.smartlab.business.service.EmailTemplateBuilder;
import com.smartlab.business.service.NotificationService;
import com.smartlab.business.service.TwilioSmsSimulatorService;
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
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationAndEmailIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private NotificationService notificationService;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private TwilioSmsSimulatorService twilioSmsSimulatorService;

    @Value("${smartlab.jwt.secret}")
    private String jwtSecret;

    private String student1Token;
    private String student2Token;
    private String adminToken;

    @BeforeEach
    void setup() {
        notificationRepository.deleteAll();
        student1Token = mintToken(201L, "student@smartlab.com", "Arun Kumar", "STUDENT", 1L, "CSE");
        student2Token = mintToken(202L, "student2@smartlab.com", "Karthik S", "STUDENT", 1L, "CSE");
        adminToken = mintToken(1L, "admin@smartlab.com", "System Admin", "ADMIN", null, null);
    }

    @Test
    void inAppNotifications_countListMarkOneReadMarkAllRead_andIdorProtection() throws Exception {
        notificationService.notifyUser(201L, "Booking Submitted", "Pending approval", NotificationType.BOOKING, 10L);
        notificationService.notifyUser(201L, "Booking Approved", "Approved for lab", NotificationType.BOOKING, 11L);
        notificationService.notifyUser(202L, "Other Student Alert", "Private alert", NotificationType.SYSTEM, 12L);

        // Unread count = 2 for student 201
        mockMvc.perform(get("/api/business/notifications/count")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(2));

        // List all returns only user 201's 2 notifications
        String listJson = mockMvc.perform(get("/api/business/notifications/all")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(2))
                .andReturn().getResponse().getContentAsString();

        Long firstId = new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(listJson).path("data").path("content").get(0).path("id").asLong();

        // IDOR check: student 202 cannot mark student 201's notification read
        mockMvc.perform(patch("/api/business/notifications/" + firstId + "/read")
                        .header("Authorization", "Bearer " + student2Token))
                .andExpect(status().isForbidden());

        // Student 201 marks individual notification read -> unread count drops to 1
        mockMvc.perform(patch("/api/business/notifications/" + firstId + "/read")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/business/notifications/count")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(1));

        // Mark all read -> unread count drops to 0
        mockMvc.perform(patch("/api/business/notifications/read-all")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.updated").value(1));

        mockMvc.perform(get("/api/business/notifications/count")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(0));
    }

    @Test
    void htmlEmailTemplatesAndTwilioSimulator_neverPretendPhysicalDelivery() throws Exception {
        Department d = new Department();
        d.setName("CSE");
        d.setCode("CSE");

        Laboratory l = new Laboratory();
        l.setDepartment(d);
        l.setName("AI Lab");
        l.setLocation("Block A-301");

        Equipment eq = new Equipment();
        eq.setLaboratory(l);
        eq.setName("Dell PowerEdge #303");
        eq.setAssetCode("EQ-CSE-303");

        Booking b = new Booking();
        b.setEquipment(eq);
        b.setBookingDate(LocalDate.now().plusDays(1));
        b.setStartTime(LocalTime.of(10, 0));
        b.setEndTime(LocalTime.of(12, 0));
        b.setQrPassCode("SL-TEST-99");

        FaultReport f = new FaultReport();
        f.setEquipment(eq);
        f.setTitle("Voltage Spike");
        f.setCategory("Electrical");
        f.setDescription("<script>alert(1)</script> Breaker tripped");
        f.setSeverity(FaultSeverity.HIGH);
        f.setReporterName("Arun");
        f.setReporterRole("STUDENT");

        MaintenanceRecord m = new MaintenanceRecord();
        m.setId(77L);
        m.setEquipment(eq);
        m.setMaintenanceType(MaintenanceType.PREVENTIVE);
        m.setPriority(FaultSeverity.HIGH);
        m.setScheduledDate(LocalDate.now().plusDays(1));
        m.setDescription("Check PSU rails");

        assertThat(EmailTemplateBuilder.bookingConfirmation("Arun", b)).contains("PENDING", "SL-TEST-99");
        assertThat(EmailTemplateBuilder.bookingApproval("Arun", b, "Approved for AI project")).contains("APPROVED", "Approved for AI project");
        assertThat(EmailTemplateBuilder.bookingRejection("Arun", b, "Exam slot conflict")).contains("REJECTED", "Exam slot conflict");
        assertThat(EmailTemplateBuilder.faultAlert("Faculty", f)).contains("&lt;script&gt;", "Breaker tripped");
        assertThat(EmailTemplateBuilder.technicianAssignment("Ramanathan", m)).contains("HIGH Priority", "#77");
        assertThat(EmailTemplateBuilder.maintenanceReminder("Ramanathan", m, true)).contains("OVERDUE");
        assertThat(EmailTemplateBuilder.maintenanceCompletion("Faculty", eq, "Replaced capacitor")).contains("AVAILABLE", "Replaced capacitor");

        // Verify Twilio simulator marks simulated=true and physicallyDelivered=false
        var smsRecord = twilioSmsSimulatorService.dispatchSmsInternal("+919876543210", "Booking approved");
        assertThat(smsRecord).isNotNull();
        assertThat(smsRecord.simulated()).isTrue();
        assertThat(smsRecord.physicallyDelivered()).isFalse();
        assertThat(smsRecord.statusLabel()).contains("Not physically delivered");

        // Admin can inspect simulator log; student is blocked (403)
        mockMvc.perform(get("/api/business/notifications/sms-simulator")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/business/notifications/sms-simulator")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].simulated").value(true))
                .andExpect(jsonPath("$.data[0].physicallyDelivered").value(false));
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
