package com.smartlab.business.dto;

import com.smartlab.business.entity.enums.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class FaultMaintenanceDtos {
    private FaultMaintenanceDtos() {}

    public record FaultReportDto(
            Long id,
            Long equipmentId,
            String equipmentName,
            String equipmentAssetCode,
            String labName,
            Long departmentId,
            String departmentCode,
            Long reportedByUserId,
            String reporterName,
            String reporterRole,
            String title,
            String description,
            String category,
            FaultSeverity severity,
            LocalDate reportedDate,
            String imageUrl,
            FaultStatus status,
            String resolutionNotes,
            Instant resolvedAt,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record CreateFaultRequest(
            @NotNull(message = "Equipment ID is required")
            Long equipmentId,

            @NotBlank(message = "Fault title is required")
            @Size(min = 3, max = 150)
            String title,

            @NotBlank(message = "Fault description is required")
            @Size(min = 5, max = 600)
            String description,

            @NotBlank(message = "Fault category is required")
            @Size(max = 80)
            String category,

            FaultSeverity severity,
            LocalDate reportedDate,

            @Size(max = 500)
            String imageUrl
    ) {}

    public record AssignFaultRequest(
            @NotNull(message = "Technician ID is required")
            Long technicianId,

            FaultSeverity priority,
            LocalDate scheduledDate,

            @Size(max = 1000)
            String maintenanceNotes
    ) {}

    public record ResolveFaultRequest(
            @NotBlank(message = "Resolution notes are required")
            @Size(min = 3, max = 600)
            String resolutionNotes
    ) {}

    public record MaintenanceDto(
            Long id,
            Long equipmentId,
            String equipmentName,
            String equipmentAssetCode,
            String labName,
            Long departmentId,
            String departmentCode,
            Long faultReportId,
            Long technicianId,
            String technicianName,
            MaintenanceType maintenanceType,
            FaultSeverity priority,
            LocalDate scheduledDate,
            String description,
            String maintenanceNotes,
            String repairNotes,
            String completionNotes,
            LocalDate completionDate,
            MaintenanceStatus status,
            Instant completedAt,
            Long verifiedByUserId,
            Instant verifiedAt,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record ScheduleMaintenanceRequest(
            @NotNull(message = "Equipment ID is required")
            Long equipmentId,

            Long technicianId,

            @NotNull(message = "Maintenance type is required")
            MaintenanceType maintenanceType,

            FaultSeverity priority,

            @NotNull(message = "Scheduled date is required")
            LocalDate scheduledDate,

            @NotBlank(message = "Description is required")
            @Size(max = 600)
            String description,

            @Size(max = 1000)
            String maintenanceNotes
    ) {}

    public record UpdateMaintenanceStatusRequest(
            @NotNull(message = "Status is required")
            MaintenanceStatus status,

            @Size(max = 1000)
            String notes
    ) {}

    public record TechnicianProgressRequest(
            @NotBlank(message = "Repair progress notes are required")
            @Size(max = 1000)
            String repairNotes
    ) {}

    public record SubmitRepairRequest(
            @NotBlank(message = "Repair notes are required")
            @Size(max = 1000)
            String repairNotes,

            @NotBlank(message = "Completion summary is required")
            @Size(max = 600)
            String completionNotes,

            LocalDate completionDate
    ) {}

    public record VerifyMaintenanceRequest(
            @Size(max = 600)
            String verificationNotes
    ) {}

    public record CompleteMaintenanceRequest(
            @NotBlank(message = "Completion notes are required")
            @Size(max = 600)
            String completionNotes
    ) {}

    public record TechnicianWorkloadDto(
            Long technicianId,
            String name,
            String employeeCode,
            String specialization,
            long scheduledCount,
            long inProgressCount,
            long pendingVerificationCount,
            long completedCount,
            long activeTotal
    ) {}

    public record PreventiveAlertDto(
            Long maintenanceId,
            Long equipmentId,
            String equipmentName,
            String assetCode,
            LocalDate scheduledDate,
            String alertType,
            String message
    ) {}

    public record MaintenanceDashboardDto(
            long openFaultsCount,
            long inProgressFaultsCount,
            long resolvedFaultsCount,
            long upcomingPreventiveCount,
            long overduePreventiveCount,
            long pendingVerificationCount,
            long completedMaintenanceCount,
            List<MaintenanceDto> upcomingPreventive,
            List<MaintenanceDto> overduePreventive,
            List<MaintenanceDto> completedMaintenance,
            List<MaintenanceDto> pendingVerification,
            List<PreventiveAlertDto> alerts
    ) {}
}
