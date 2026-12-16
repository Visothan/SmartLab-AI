package com.smartlab.business.dto;

import com.smartlab.business.entity.enums.RecordStatus;
import jakarta.validation.constraints.*;
import java.time.Instant;

public final class UserProfileDtos {
    private UserProfileDtos() {}

    public record StudentDto(
            Long id,
            Long userId,
            Long departmentId,
            String departmentCode,
            String departmentName,
            String name,
            String email,
            String registerNumber,
            Integer yearOfStudy,
            String section,
            String phone,
            RecordStatus status,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record StudentRequest(
            Long userId,

            @NotNull(message = "Department ID is required")
            Long departmentId,

            @NotBlank(message = "Student name is required")
            @Size(max = 100)
            String name,

            @NotBlank(message = "Email is required")
            @Email(message = "Valid email format is required")
            String email,

            @NotBlank(message = "Register number is required")
            @Size(max = 50)
            String registerNumber,

            @NotNull @Min(1) @Max(6)
            Integer yearOfStudy,

            @Size(max = 10)
            String section,

            @Size(max = 25)
            String phone,

            RecordStatus status
    ) {}

    public record FacultyDto(
            Long id,
            Long userId,
            Long departmentId,
            String departmentCode,
            String departmentName,
            Long assignedLabId,
            String assignedLabName,
            String name,
            String email,
            String employeeCode,
            String designation,
            String phone,
            RecordStatus status,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record FacultyRequest(
            Long userId,

            @NotNull(message = "Department ID is required")
            Long departmentId,

            Long assignedLabId,

            @NotBlank(message = "Faculty name is required")
            @Size(max = 100)
            String name,

            @NotBlank(message = "Email is required")
            @Email(message = "Valid email format is required")
            String email,

            @NotBlank(message = "Employee code is required")
            @Size(max = 50)
            String employeeCode,

            @NotBlank(message = "Designation is required")
            @Size(max = 100)
            String designation,

            @Size(max = 25)
            String phone,

            RecordStatus status
    ) {}

    public record TechnicianDto(
            Long id,
            Long departmentId,
            String departmentCode,
            String name,
            String email,
            String employeeCode,
            String specialization,
            String phone,
            RecordStatus status,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record TechnicianRequest(
            Long departmentId,

            @NotBlank(message = "Technician name is required")
            @Size(max = 100)
            String name,

            @NotBlank(message = "Email is required")
            @Email(message = "Valid email format is required")
            String email,

            @NotBlank(message = "Employee code is required")
            @Size(max = 50)
            String employeeCode,

            @NotBlank(message = "Specialization is required")
            @Size(max = 150)
            String specialization,

            @Size(max = 25)
            String phone,

            RecordStatus status
    ) {}
}
