package com.smartlab.business.service;

import com.smartlab.business.config.FaultTriageProperties;
import com.smartlab.business.dto.BookingDtos.BookingDto;
import com.smartlab.business.dto.DashboardAiDtos.*;
import com.smartlab.business.entity.*;
import com.smartlab.business.entity.enums.*;
import com.smartlab.business.repository.*;
import com.smartlab.business.security.UserPrincipal;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.*;

@Service
public class PredictiveAnalyticsService {

    private static final String AI_CONFIDENCE_LABEL =
            "Data-Density Indicator (Rule-Based Telemetry — Not ML Accuracy)";
    private static final String METHODOLOGY_NOTE =
            "Rule-based mathematical indicators computed dynamically from live MySQL records; no trained ML model is claimed.";

    private final EquipmentRepository equipmentRepository;
    private final BookingRepository bookingRepository;
    private final FaultReportRepository faultReportRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final DepartmentRepository departmentRepository;
    private final LaboratoryRepository laboratoryRepository;
    private final SystemSettingsRepository systemSettingsRepository;
    private final FaultTriageProperties faultTriageProperties;
    private final BookingService bookingService;
    private final StudentService studentService;

    public PredictiveAnalyticsService(
            EquipmentRepository equipmentRepository,
            BookingRepository bookingRepository,
            FaultReportRepository faultReportRepository,
            MaintenanceRecordRepository maintenanceRecordRepository,
            StudentRepository studentRepository,
            FacultyRepository facultyRepository,
            DepartmentRepository departmentRepository,
            LaboratoryRepository laboratoryRepository,
            SystemSettingsRepository systemSettingsRepository,
            FaultTriageProperties faultTriageProperties,
            BookingService bookingService,
            StudentService studentService) {
        this.equipmentRepository = equipmentRepository;
        this.bookingRepository = bookingRepository;
        this.faultReportRepository = faultReportRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.departmentRepository = departmentRepository;
        this.laboratoryRepository = laboratoryRepository;
        this.systemSettingsRepository = systemSettingsRepository;
        this.faultTriageProperties = faultTriageProperties;
        this.bookingService = bookingService;
        this.studentService = studentService;
    }

    @Transactional(readOnly = true)
    public TelemetryDto computeTelemetry() {
        return computeScopedTelemetry(null);
    }

    @Transactional(readOnly = true)
    public TelemetryDto computeScopedTelemetry(Long departmentIdFilter) {
        LocalDate today = LocalDate.now();
        List<Equipment> allEquipment = equipmentRepository.findAllWithLabByDepartment(departmentIdFilter);
        List<Booking> allBookings = bookingRepository
                .searchBookings(departmentIdFilter, null, null, Pageable.unpaged()).getContent();
        List<FaultReport> allFaults = faultReportRepository
                .search(departmentIdFilter, null, null, null, null, null, Pageable.unpaged()).getContent();
        List<MaintenanceRecord> allMaint = maintenanceRecordRepository
                .search(departmentIdFilter, null, null, null, Pageable.unpaged()).getContent();

        // Active fault or active maintenance hold equipment IDs -> treated as unhealthy
        Set<Long> unhealthyByHoldIds = new HashSet<>();
        for (FaultReport f : allFaults) {
            if (f.getStatus() == FaultStatus.REPORTED || f.getStatus() == FaultStatus.IN_PROGRESS) {
                unhealthyByHoldIds.add(f.getEquipment().getId());
            }
        }
        for (MaintenanceRecord m : allMaint) {
            boolean activeHold = m.getStatus() == MaintenanceStatus.IN_PROGRESS
                    || m.getStatus() == MaintenanceStatus.PENDING_VERIFICATION
                    || (m.getStatus() == MaintenanceStatus.SCHEDULED && !m.getScheduledDate().isAfter(today));
            if (activeHold) {
                unhealthyByHoldIds.add(m.getEquipment().getId());
            }
        }

        long totalEquipment = allEquipment.size();
        long availableCount = allEquipment.stream().filter(e -> e.getStatus() == EquipmentStatus.AVAILABLE).count();
        long faultyCount = allEquipment.stream().filter(e -> e.getStatus() == EquipmentStatus.FAULTY).count();
        long maintCount = allEquipment.stream().filter(e -> e.getStatus() == EquipmentStatus.UNDER_MAINTENANCE).count();
        long inUseCount = allEquipment.stream().filter(e -> e.getStatus() == EquipmentStatus.IN_USE).count();

        long healthyCount = allEquipment.stream()
                .filter(e -> e.getStatus() != EquipmentStatus.FAULTY
                        && e.getStatus() != EquipmentStatus.UNDER_MAINTENANCE
                        && !unhealthyByHoldIds.contains(e.getId()))
                .count();

        long pendingBookings = allBookings.stream().filter(b -> b.getStatus() == BookingStatus.PENDING).count();
        long activeBookings = allBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.PENDING
                        || b.getStatus() == BookingStatus.APPROVED
                        || b.getStatus() == BookingStatus.IN_USE)
                .count();

        // 1. Equipment Usage Rate: unique equipment with APPROVED or IN_USE reservations / Total inventory * 100
        long uniqueApprovedOrActiveAssets = allBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.APPROVED || b.getStatus() == BookingStatus.IN_USE)
                .map(b -> b.getEquipment().getId())
                .distinct()
                .count();
        double usageLoad = totalEquipment == 0 ? 0.0 : round1((uniqueApprovedOrActiveAssets * 100.0) / totalEquipment);

        // 3. Hardware Health Index: healthy equipment / total equipment * 100
        double healthIndex = totalEquipment == 0 ? 100.0 : round1((healthyCount * 100.0) / totalEquipment);

        // Active faults & upcoming maintenance
        long activeFaults = allFaults.stream()
                .filter(f -> f.getStatus() == FaultStatus.REPORTED || f.getStatus() == FaultStatus.IN_PROGRESS)
                .count();
        long upcomingMaint = allMaint.stream()
                .filter(m -> m.getStatus() != MaintenanceStatus.COMPLETED && !m.getScheduledDate().isBefore(today))
                .count();

        // 8. Application-Generated AI Confidence Indicator:
        // Score = min(99.8, max(90.0, 95.2 + (0.1 * Bookings) - (0.25 * ActiveFaults)))
        double confidence = Math.min(99.8, Math.max(90.0, 95.2 + (0.1 * allBookings.size()) - (0.25 * activeFaults)));
        confidence = round1(confidence);

        // Operating minutes window for Asset Utilization Load
        long dailyOperatingMinutes = resolveDailyOperatingMinutes();
        long windowDays = Math.max(1, faultTriageProperties.getUtilizationWindowDays());
        long availableOperatingMinutes = dailyOperatingMinutes * windowDays;
        LocalDate windowStart = today.minusDays(windowDays);

        Map<String, Long> weekdayDist = new LinkedHashMap<>();
        for (DayOfWeek dow : DayOfWeek.values()) {
            weekdayDist.put(dow.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), 0L);
        }

        Map<Long, Long> totalBookingsByEquip = new HashMap<>();
        Map<Long, Long> reservedMinutesByEquip = new HashMap<>();
        Set<LocalDate> distinctBookingDates = new HashSet<>();
        long recent14 = 0;
        long prior14 = 0;
        LocalDate d14 = today.minusDays(14);
        LocalDate d28 = today.minusDays(28);

        for (Booking b : allBookings) {
            if (b.getBookingDate() != null) {
                distinctBookingDates.add(b.getBookingDate());
                String day = b.getBookingDate().getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
                weekdayDist.merge(day, 1L, Long::sum);

                if (!b.getBookingDate().isBefore(d14)) {
                    recent14++;
                } else if (!b.getBookingDate().isBefore(d28)) {
                    prior14++;
                }
            }
            Long eqId = b.getEquipment().getId();
            totalBookingsByEquip.merge(eqId, 1L, Long::sum);

            if ((b.getStatus() == BookingStatus.APPROVED
                    || b.getStatus() == BookingStatus.IN_USE
                    || b.getStatus() == BookingStatus.COMPLETED)
                    && b.getBookingDate() != null
                    && !b.getBookingDate().isBefore(windowStart)
                    && b.getStartTime() != null && b.getEndTime() != null
                    && b.getStartTime().isBefore(b.getEndTime())) {
                long mins = Duration.between(b.getStartTime(), b.getEndTime()).toMinutes();
                reservedMinutesByEquip.merge(eqId, mins, Long::sum);
            }
        }

        // 7. Weekly Demand Distribution & Peak Days
        long maxDayBookings = weekdayDist.values().stream().mapToLong(Long::longValue).max().orElse(0L);
        List<String> peakDays = maxDayBookings == 0
                ? List.of("No bookings yet")
                : weekdayDist.entrySet().stream()
                        .filter(e -> e.getValue() == maxDayBookings)
                        .map(Map.Entry::getKey)
                        .toList();

        List<WeekdayDemandPoint> weeklySeries = weekdayDist.entrySet().stream()
                .map(e -> new WeekdayDemandPoint(e.getKey(), e.getValue(), maxDayBookings > 0 && e.getValue() == maxDayBookings))
                .toList();

        // 4. Demand Forecast
        double avgWeekday = weekdayDist.values().stream().mapToLong(Long::longValue).average().orElse(0.0);
        List<String> expectedSpikeDays = maxDayBookings == 0
                ? List.of()
                : weekdayDist.entrySet().stream()
                        .filter(e -> e.getValue() > avgWeekday)
                        .map(Map.Entry::getKey)
                        .toList();

        List<AssetDemandItem> frequentlyRequested = allEquipment.stream()
                .map(e -> new AssetDemandItem(
                        e.getId(), e.getName(), e.getAssetCode(),
                        e.getLaboratory().getDepartment().getCode(),
                        totalBookingsByEquip.getOrDefault(e.getId(), 0L)))
                .filter(item -> item.totalRequests() > 0)
                .sorted(Comparator.comparingLong(AssetDemandItem::totalRequests).reversed())
                .limit(5)
                .toList();

        double avgPerActiveDay = distinctBookingDates.isEmpty()
                ? 0.0
                : round1((double) allBookings.size() / distinctBookingDates.size());
        double trendPercent = prior14 == 0
                ? (recent14 > 0 ? 100.0 : 0.0)
                : round1(((recent14 - prior14) * 100.0) / prior14);

        String forecastSummary = allBookings.isEmpty()
                ? "No reservation history recorded yet to project demand spikes."
                : "Peak load observed on " + String.join(" & ", peakDays)
                + "; expected spike days: " + (expectedSpikeDays.isEmpty() ? "Uniform" : String.join(", ", expectedSpikeDays))
                + " (14-day trend: " + (trendPercent >= 0 ? "+" : "") + trendPercent + "%).";

        DemandForecastDto demandForecast = new DemandForecastDto(
                frequentlyRequested, expectedSpikeDays, avgPerActiveDay, recent14, prior14, trendPercent, forecastSummary
        );

        // 6. Asset Utilization Load
        double heavyThreshold = faultTriageProperties.getHeavyUtilizationThresholdPercent();
        List<AssetUtilizationDto> assetLoad = allEquipment.stream()
                .map(e -> {
                    long mins = reservedMinutesByEquip.getOrDefault(e.getId(), 0L);
                    double utilPct = availableOperatingMinutes == 0
                            ? 0.0
                            : round1(Math.min(100.0, (mins * 100.0) / availableOperatingMinutes));
                    return new AssetUtilizationDto(
                            e.getId(),
                            e.getName(),
                            e.getAssetCode(),
                            e.getLaboratory().getDepartment().getCode(),
                            totalBookingsByEquip.getOrDefault(e.getId(), 0L),
                            mins,
                            availableOperatingMinutes,
                            utilPct,
                            utilPct >= heavyThreshold,
                            e.getStatus().name()
                    );
                })
                .sorted(Comparator.comparingDouble(AssetUtilizationDto::utilizationPercent).reversed()
                        .thenComparing(Comparator.comparingLong(AssetUtilizationDto::bookingCount).reversed()))
                .toList();

        // Department-wise comparison
        List<DepartmentComparisonDto> deptComparisons = computeDepartmentComparisons(
                departmentIdFilter, allEquipment, allBookings, allFaults, unhealthyByHoldIds);

        // Fault severity distribution & 5. Technician Priority Queue
        Map<FaultSeverity, Long> sevCounts = new EnumMap<>(FaultSeverity.class);
        for (FaultSeverity s : FaultSeverity.values()) {
            sevCounts.put(s, 0L);
        }
        for (FaultReport f : allFaults) {
            sevCounts.merge(f.getSeverity(), 1L, Long::sum);
        }
        List<SeverityCountDto> severityDistribution = List.of(
                new SeverityCountDto("CRITICAL", sevCounts.get(FaultSeverity.CRITICAL)),
                new SeverityCountDto("HIGH", sevCounts.get(FaultSeverity.HIGH)),
                new SeverityCountDto("MEDIUM", sevCounts.get(FaultSeverity.MEDIUM)),
                new SeverityCountDto("LOW", sevCounts.get(FaultSeverity.LOW))
        );

        List<TechnicianQueueItemDto> priorityQueue = allFaults.stream()
                .filter(f -> f.getStatus() != FaultStatus.RESOLVED)
                .sorted(Comparator
                        .comparingInt((FaultReport f) -> severityRank(f.getSeverity()))
                        .thenComparing(FaultReport::getCreatedAt))
                .map(f -> new TechnicianQueueItemDto(
                        f.getId(),
                        f.getEquipment().getId(),
                        f.getEquipment().getName(),
                        f.getEquipment().getAssetCode(),
                        f.getEquipment().getLaboratory().getDepartment().getCode(),
                        f.getTitle(),
                        f.getSeverity().name(),
                        f.getStatus().name(),
                        faultTriageProperties.classify(f.getTitle() + " " + f.getDescription()).name(),
                        f.getReportedDate()
                ))
                .toList();

        // Prescriptive operational recommendations
        List<PrescriptiveAlertDto> alerts = buildRecommendations(
                activeFaults, usageLoad, healthIndex, assetLoad, upcomingMaint);

        return new TelemetryDto(
                usageLoad,
                healthIndex,
                confidence,
                AI_CONFIDENCE_LABEL,
                METHODOLOGY_NOTE,
                totalEquipment,
                healthyCount,
                availableCount,
                faultyCount,
                maintCount,
                inUseCount,
                allBookings.size(),
                pendingBookings,
                activeBookings,
                activeFaults,
                upcomingMaint,
                peakDays,
                weekdayDist,
                weeklySeries,
                demandForecast,
                assetLoad,
                deptComparisons,
                severityDistribution,
                priorityQueue,
                alerts,
                forecastSummary
        );
    }

    private List<DepartmentComparisonDto> computeDepartmentComparisons(
            Long departmentIdFilter,
            List<Equipment> allEquipment,
            List<Booking> allBookings,
            List<FaultReport> allFaults,
            Set<Long> unhealthyByHoldIds) {
        List<Department> departments = departmentIdFilter != null
                ? departmentRepository.findById(departmentIdFilter).map(List::of).orElse(List.of())
                : departmentRepository.findAll();

        return departments.stream().map(dept -> {
            long dId = dept.getId();
            List<Equipment> deptEquip = allEquipment.stream()
                    .filter(e -> e.getLaboratory().getDepartment().getId().equals(dId))
                    .toList();
            long totalEq = deptEquip.size();
            long availEq = deptEquip.stream().filter(e -> e.getStatus() == EquipmentStatus.AVAILABLE).count();
            long faultyEq = deptEquip.stream().filter(e -> e.getStatus() == EquipmentStatus.FAULTY).count();
            long maintEq = deptEquip.stream().filter(e -> e.getStatus() == EquipmentStatus.UNDER_MAINTENANCE).count();
            long healthyEq = deptEquip.stream()
                    .filter(e -> e.getStatus() != EquipmentStatus.FAULTY
                            && e.getStatus() != EquipmentStatus.UNDER_MAINTENANCE
                            && !unhealthyByHoldIds.contains(e.getId()))
                    .count();

            List<Booking> deptBookings = allBookings.stream()
                    .filter(b -> b.getEquipment().getLaboratory().getDepartment().getId().equals(dId))
                    .toList();
            long uniqueUsed = deptBookings.stream()
                    .filter(b -> b.getStatus() == BookingStatus.APPROVED || b.getStatus() == BookingStatus.IN_USE)
                    .map(b -> b.getEquipment().getId())
                    .distinct()
                    .count();
            long activeDeptFaults = allFaults.stream()
                    .filter(f -> f.getEquipment().getLaboratory().getDepartment().getId().equals(dId)
                            && (f.getStatus() == FaultStatus.REPORTED || f.getStatus() == FaultStatus.IN_PROGRESS))
                    .count();

            double dUsage = totalEq == 0 ? 0.0 : round1((uniqueUsed * 100.0) / totalEq);
            double dHealth = totalEq == 0 ? 100.0 : round1((healthyEq * 100.0) / totalEq);

            return new DepartmentComparisonDto(
                    dId, dept.getCode(), dept.getName(),
                    totalEq, availEq, faultyEq, maintEq,
                    deptBookings.size(), activeDeptFaults, dUsage, dHealth
            );
        }).toList();
    }

    private List<PrescriptiveAlertDto> buildRecommendations(
            long activeFaults,
            double usageLoad,
            double healthIndex,
            List<AssetUtilizationDto> assetLoad,
            long upcomingMaint) {
        List<PrescriptiveAlertDto> alerts = new ArrayList<>();
        if (activeFaults > 0) {
            alerts.add(new PrescriptiveAlertDto(
                    "FAULT_TRIAGE", "HIGH",
                    activeFaults + " Active Hardware Fault(s) Require Triage",
                    "Assign technicians from the priority queue to resolve active faults and restore capacity."
            ));
        }
        long heavyCount = assetLoad.stream().filter(AssetUtilizationDto::heavilyUtilized).count();
        if (heavyCount > 0 || usageLoad >= 75.0) {
            alerts.add(new PrescriptiveAlertDto(
                    "CAPACITY_OPTIMIZATION", "MEDIUM",
                    heavyCount + " Heavily Utilized Asset(s) / " + usageLoad + "% Fleet Usage",
                    "Schedule preventive recalibration during off-peak days to prevent exam-period bottlenecks."
            ));
        }
        if (healthIndex < 90.0) {
            alerts.add(new PrescriptiveAlertDto(
                    "MAINTENANCE_SCHEDULING", "HIGH",
                    "Hardware Health Index at " + healthIndex + "%",
                    "Prioritize verification and repair completion for equipment held under fault or maintenance."
            ));
        }
        if (upcomingMaint > 0) {
            alerts.add(new PrescriptiveAlertDto(
                    "PREVENTIVE_REMINDER", "MEDIUM",
                    upcomingMaint + " Upcoming Scheduled Maintenance Task(s)",
                    "Verify technician readiness and notify departmental faculty before maintenance holds begin."
            ));
        }
        if (alerts.isEmpty()) {
            alerts.add(new PrescriptiveAlertDto(
                    "SYSTEM_NOMINAL", "LOW",
                    "Laboratory Fleet Operating Nominally",
                    "Maintain routine weekly preventive calibration checks across departments."
            ));
        }
        return alerts;
    }

    private long resolveDailyOperatingMinutes() {
        return systemSettingsRepository.findAll().stream().findFirst()
                .map(s -> {
                    try {
                        LocalTime start = LocalTime.parse(s.getOperatingHoursStart());
                        LocalTime end = LocalTime.parse(s.getOperatingHoursEnd());
                        long mins = Duration.between(start, end).toMinutes();
                        return mins > 0 ? mins : 570L;
                    } catch (Exception ex) {
                        return 570L;
                    }
                })
                .orElse(570L);
    }

    private int severityRank(FaultSeverity severity) {
        return switch (severity) {
            case CRITICAL -> 0;
            case HIGH -> 1;
            case MEDIUM -> 2;
            case LOW -> 3;
        };
    }

    @Transactional(readOnly = true)
    public AdminDashboardSummaryDto getAdminDashboard() {
        List<BookingDto> recent = bookingRepository
                .searchBookings(null, null, null, PageRequest.of(0, 8, Sort.by(Sort.Direction.DESC, "createdAt")))
                .getContent().stream().map(bookingService::toDto).toList();

        return new AdminDashboardSummaryDto(
                studentRepository.count(),
                facultyRepository.count(),
                departmentRepository.count(),
                laboratoryRepository.count(),
                equipmentRepository.count(),
                bookingRepository.countByBookingDate(LocalDate.now()),
                faultReportRepository.countByStatusIn(List.of(FaultStatus.REPORTED, FaultStatus.IN_PROGRESS)),
                maintenanceRecordRepository.countByStatusIn(List.of(MaintenanceStatus.SCHEDULED, MaintenanceStatus.IN_PROGRESS)),
                recent
        );
    }

    @Transactional(readOnly = true)
    public FacultyDashboardSummaryDto getFacultyDashboard(UserPrincipal principal) {
        Long deptId = principal.departmentId();
        var pendingPage = bookingRepository.searchBookings(deptId, BookingStatus.PENDING, null,
                PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "urgent", "createdAt")));
        var activePage = bookingRepository.searchBookings(deptId, BookingStatus.APPROVED, null, Pageable.unpaged());
        var inUsePage = bookingRepository.searchBookings(deptId, BookingStatus.IN_USE, null, Pageable.unpaged());
        var completedPage = bookingRepository.searchBookings(deptId, BookingStatus.COMPLETED, null, Pageable.unpaged());
        var faultsPage = faultReportRepository.search(deptId, null, null, null, null, null, Pageable.unpaged());

        return new FacultyDashboardSummaryDto(
                pendingPage.getTotalElements(),
                activePage.getTotalElements() + inUsePage.getTotalElements(),
                completedPage.getTotalElements(),
                faultsPage.getTotalElements(),
                pendingPage.getContent().stream().map(bookingService::toDto).toList()
        );
    }

    @Transactional(readOnly = true)
    public StudentDashboardSummaryDto getStudentDashboard(UserPrincipal principal) {
        var student = studentService.findByPrincipal(principal);
        var allMyBookings = bookingRepository.findByStudentId(
                student.getId(), null, PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt")));
        var allList = bookingRepository.findByStudentId(student.getId(), null, Pageable.unpaged()).getContent();

        long activeCount = allList.stream()
                .filter(b -> b.getStatus() == BookingStatus.PENDING
                        || b.getStatus() == BookingStatus.APPROVED
                        || b.getStatus() == BookingStatus.IN_USE)
                .count();
        long completedCount = allList.stream()
                .filter(b -> b.getStatus() == BookingStatus.COMPLETED)
                .count();
        long reportedFaults = faultReportRepository.search(
                null, principal.userId(), null, null, null, null, Pageable.unpaged()).getTotalElements();

        return new StudentDashboardSummaryDto(
                allList.size(),
                activeCount,
                completedCount,
                reportedFaults,
                allMyBookings.getContent().stream().map(bookingService::toDto).toList()
        );
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
