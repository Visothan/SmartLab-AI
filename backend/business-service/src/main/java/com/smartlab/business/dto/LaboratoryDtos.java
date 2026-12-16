package com.smartlab.business.dto;

import com.smartlab.business.entity.enums.RecordStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class LaboratoryDtos {
    private LaboratoryDtos() {}

    public record LaboratoryDto(
            Long id,
            Long departmentId,
            String departmentCode,
            String departmentName,
            String name,
            String code,
            String location,
            Integer capacity,
            String description,
            RecordStatus status,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record LaboratoryRequest(
            @NotNull(message = "Department ID is required")
            Long departmentId,

            @NotBlank(message = "Laboratory name is required")
            @Size(max = 150)
            String name,

            @NotBlank(message = "Laboratory code is required")
            @Size(max = 40)
            String code,

            @NotBlank(message = "Location is required")
            @Size(max = 150)
            String location,

            @NotNull(message = "Capacity is required")
            @Min(value = 1, message = "Capacity must be at least 1")
            Integer capacity,

            @Size(max = 500)
            String description,

            RecordStatus status
    ) {}
}
