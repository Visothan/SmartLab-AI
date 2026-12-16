package com.smartlab.business.dto;

import com.smartlab.business.entity.enums.RecordStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class DepartmentDtos {
    private DepartmentDtos() {}

    public record DepartmentDto(
            Long id,
            String name,
            String code,
            String hodName,
            String description,
            RecordStatus status,
            long labCount,
            long facultyCount,
            long studentCount,
            long equipmentCount,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record DepartmentStatsDto(
            Long departmentId,
            String departmentCode,
            String departmentName,
            long totalLabs,
            long activeLabs,
            long totalStudents,
            long totalFaculty,
            long totalEquipment,
            long availableEquipment,
            long faultyEquipment,
            long underMaintenanceEquipment,
            long activeBookings,
            long openFaults
    ) {}

    public record DepartmentRequest(
            @NotBlank(message = "Department name is required")
            @Size(max = 120)
            String name,

            @NotBlank(message = "Department code is required")
            @Size(max = 30)
            String code,

            @Size(max = 100)
            String hodName,

            @Size(max = 500)
            String description,

            RecordStatus status
    ) {}

    public record UpdateHodRequest(
            @NotBlank(message = "HOD name is required")
            @Size(max = 100)
            String hodName
    ) {}
}
