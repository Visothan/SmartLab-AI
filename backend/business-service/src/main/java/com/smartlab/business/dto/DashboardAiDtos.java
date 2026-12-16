package com.smartlab.business.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class DashboardAiDtos {
    private DashboardAiDtos() {}

    public record TelemetryDto(
            double equipmentUsageLoad,
            double hardwareHealthIndex,
            double aiConfidenceIndicator,
            String aiConfidenceLabel,
            String methodologyNote,
            long monitoredAssetsCount,
            long healthyAssetsCount,
            long availableEquipmentCount,
            long faultyEquipmentCount,
            long underMaintenanceEquipmentCount,
            long inUseEquipmentCount,
            long totalBookingsCount,
            long pendingBookingsCount,
            long activeBookingsCount,
            long activeFaultsCount,
            long upcomingMaintenanceCount,
            List<String> peakDemandDays,
            Map<String, Long> weeklyDemandDistribution,
            List<WeekdayDemandPoint> weeklyDemandSeries,
            DemandForecastDto demandForecast,
            List<AssetUtilizationDto> assetUtilizationLoad,
            List<DepartmentComparisonDto> departmentComparisons,
            List<SeverityCountDto> faultSeverityDistribution,
            List<TechnicianQueueItemDto> technicianPriorityQueue,
            List<PrescriptiveAlertDto> prescriptiveRecommendations,
            String demandForecastSummary
    ) {}

    public record WeekdayDemandPoint(
            String day,
            long bookings,
            boolean peak
    ) {}

    public record DemandForecastDto(
            List<AssetDemandItem> frequentlyRequestedEquipment,
            List<String> expectedSpikeDays,
            double averageBookingsPerDay,
            long recent14DayBookings,
            long prior14DayBookings,
            double trendPercent,
            String summary
    ) {}

    public record AssetDemandItem(
            Long equipmentId,
            String equipmentName,
            String assetCode,
            String departmentCode,
            long totalRequests
    ) {}

    public record AssetUtilizationDto(
            Long equipmentId,
            String equipmentName,
            String assetCode,
            String departmentCode,
            long bookingCount,
            long reservedMinutes,
            long availableOperatingMinutes,
            double utilizationPercent,
            boolean heavilyUtilized,
            String status
    ) {}

    public record DepartmentComparisonDto(
            Long departmentId,
            String departmentCode,
            String departmentName,
            long totalEquipment,
            long availableEquipment,
            long faultyEquipment,
            long underMaintenanceEquipment,
            long totalBookings,
            long activeFaults,
            double usageRate,
            double healthIndex
    ) {}

    public record SeverityCountDto(
            String severity,
            long count
    ) {}

    public record TechnicianQueueItemDto(
            Long faultId,
            Long equipmentId,
            String equipmentName,
            String assetCode,
            String departmentCode,
            String title,
            String severity,
            String status,
            String triageRuleMatched,
            LocalDate reportedDate
    ) {}

    public record PrescriptiveAlertDto(
            String category,
            String severity,
            String title,
            String recommendation
    ) {}

    public record AdminDashboardSummaryDto(
            long totalStudents,
            long totalFaculty,
            long totalDepartments,
            long totalLaboratories,
            long totalEquipment,
            long todaysBookings,
            long pendingFaults,
            long pendingMaintenance,
            List<BookingDtos.BookingDto> recentBookings
    ) {}

    public record FacultyDashboardSummaryDto(
            long pendingApprovals,
            long activeBookings,
            long completedBookings,
            long departmentFaultReports,
            List<BookingDtos.BookingDto> pendingQueue
    ) {}

    public record StudentDashboardSummaryDto(
            long totalBookings,
            long activeBookings,
            long completedBookings,
            long reportedFaults,
            List<BookingDtos.BookingDto> recentActivity
    ) {}

    public record ChatRequest(
            @NotBlank(message = "Message is required")
            @Size(max = 1000)
            String message,

            String model,
            List<Map<String, String>> history
    ) {}

    public record ChatResponse(
            String response,
            String model,
            String source,
            boolean inScope
    ) {}
}
