package com.smartlab.business.controller;

import com.smartlab.business.dto.ApiResponse;
import com.smartlab.business.dto.NotificationAuditDtos.NotificationDto;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.security.SecurityUtils;
import com.smartlab.business.service.NotificationService;
import com.smartlab.business.service.TwilioSmsSimulatorService;
import com.smartlab.business.service.TwilioSmsSimulatorService.SmsDispatchRecord;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/business/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final TwilioSmsSimulatorService smsSimulatorService;

    public NotificationController(
            NotificationService notificationService,
            TwilioSmsSimulatorService smsSimulatorService) {
        this.notificationService = notificationService;
        this.smsSimulatorService = smsSimulatorService;
    }

    @GetMapping("/all")
    public ResponseEntity<ApiResponse<PagedResponse<NotificationDto>>> list(
            @PageableDefault(size = 25) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Notifications fetched",
                notificationService.getForUser(SecurityUtils.currentUser().userId(), pageable)));
    }

    @GetMapping("/count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> unreadCount() {
        long count = notificationService.getUnreadCount(SecurityUtils.currentUser().userId());
        return ResponseEntity.ok(ApiResponse.ok("Unread notification count", Map.of("unreadCount", count)));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<ApiResponse<Void>> markRead(@PathVariable Long id) {
        notificationService.markRead(id, SecurityUtils.currentUser());
        return ResponseEntity.ok(ApiResponse.ok("Notification marked as read", null));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> markAllRead() {
        int updated = notificationService.markAllRead(SecurityUtils.currentUser().userId());
        return ResponseEntity.ok(ApiResponse.ok("All notifications marked as read", Map.of("updated", updated)));
    }

    @GetMapping("/sms-simulator")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<SmsDispatchRecord>>> smsSimulatorLogs() {
        return ResponseEntity.ok(ApiResponse.ok("Twilio SMS simulator logs fetched", smsSimulatorService.getRecentLogs()));
    }
}
