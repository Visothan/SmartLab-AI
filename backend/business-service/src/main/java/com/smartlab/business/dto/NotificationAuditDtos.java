package com.smartlab.business.dto;

import com.smartlab.business.entity.enums.NotificationType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class NotificationAuditDtos {
    private NotificationAuditDtos() {}

    public record NotificationDto(
            Long id,
            Long userId,
            String title,
            String message,
            NotificationType type,
            Long referenceId,
            boolean read,
            Instant createdAt
    ) {}

    public record AuditLogDto(
            Long id,
            Long actorUserId,
            String actorEmail,
            String actorRole,
            Long departmentId,
            String action,
            String entityType,
            Long entityId,
            String details,
            Instant createdAt
    ) {}

    public record ContactMessageDto(
            Long id,
            String name,
            String email,
            String subject,
            String message,
            String category,
            boolean read,
            boolean starred,
            String replyMessage,
            Instant repliedAt,
            Instant createdAt
    ) {}

    public record CreateContactMessageRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(max = 200) String subject,
            @NotBlank @Size(max = 2000) String message,
            @Size(max = 60) String category
    ) {}

    public record ReplyContactRequest(
            @NotBlank @Size(max = 2000) String replyMessage
    ) {}

    public record SystemSettingsDto(
            Long id,
            String institutionName,
            String operatingHoursStart,
            String operatingHoursEnd,
            Integer maxBookingHours,
            boolean emailAlertsEnabled,
            boolean smsSimulatorEnabled,
            Instant updatedAt
    ) {}

    public record UpdateSystemSettingsRequest(
            @NotBlank @Size(max = 200) String institutionName,
            @NotBlank @Size(max = 20) String operatingHoursStart,
            @NotBlank @Size(max = 20) String operatingHoursEnd,
            @NotNull @Min(1) Integer maxBookingHours,
            boolean emailAlertsEnabled,
            boolean smsSimulatorEnabled
    ) {}
}
