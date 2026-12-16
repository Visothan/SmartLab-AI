package com.smartlab.business.dto;

import com.smartlab.business.entity.enums.EquipmentStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;

public final class EquipmentDtos {
    private EquipmentDtos() {}

    public record EquipmentDto(
            Long id,
            Long labId,
            String labName,
            String labLocation,
            Long departmentId,
            String departmentCode,
            String departmentName,
            String name,
            String assetCode,
            String serialNumber,
            String category,
            String manufacturer,
            String modelNumber,
            String location,
            Integer quantity,
            String imageUrl,
            String description,
            LocalDate purchaseDate,
            String warrantyDetails,
            LocalDate warrantyExpiryDate,
            EquipmentStatus status,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record EquipmentRequest(
            @NotNull(message = "Laboratory ID is required")
            Long labId,

            @NotBlank(message = "Equipment name is required")
            @Size(max = 150)
            String name,

            // Optional on create: auto-generated if blank
            @Size(max = 50)
            String assetCode,

            @Size(max = 80)
            String serialNumber,

            @NotBlank(message = "Category is required")
            @Size(max = 80)
            String category,

            @Size(max = 100)
            String manufacturer,

            @Size(max = 100)
            String modelNumber,

            @Size(max = 150)
            String location,

            @Min(value = 1, message = "Quantity must be at least 1")
            Integer quantity,

            @Size(max = 500)
            String imageUrl,

            @Size(max = 600)
            String description,

            LocalDate purchaseDate,

            @Size(max = 255)
            String warrantyDetails,

            LocalDate warrantyExpiryDate,

            EquipmentStatus status
    ) {}

    public record UpdateEquipmentStatusRequest(
            @NotNull(message = "Equipment status is required")
            EquipmentStatus status
    ) {}
}
