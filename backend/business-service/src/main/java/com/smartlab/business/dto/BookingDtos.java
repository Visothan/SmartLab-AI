package com.smartlab.business.dto;

import com.smartlab.business.entity.enums.BookingStatus;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public final class BookingDtos {
    private BookingDtos() {}

    public record BookingDto(
            Long id,
            Long studentId,
            String studentName,
            String studentRegisterNumber,
            String studentEmail,
            Long equipmentId,
            String equipmentName,
            String equipmentAssetCode,
            Long labId,
            String labName,
            Long departmentId,
            String departmentCode,
            String departmentName,
            LocalDate bookingDate,
            LocalTime startTime,
            LocalTime endTime,
            BookingStatus status,
            String purpose,
            boolean urgent,
            String facultyRemarks,
            String rejectionReason,
            String reviewedByFacultyName,
            String qrPassCode,
            Instant issuedAt,
            Instant completedAt,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record CreateBookingRequest(
            @NotNull(message = "Equipment ID is required")
            Long equipmentId,

            @NotNull(message = "Booking date is required")
            @FutureOrPresent(message = "Booking date cannot be in the past")
            LocalDate bookingDate,

            @NotNull(message = "Start time is required")
            LocalTime startTime,

            @NotNull(message = "End time is required")
            LocalTime endTime,

            @NotBlank(message = "Project or experiment purpose is required")
            @Size(min = 5, max = 500)
            String purpose,

            boolean urgent
    ) {}

    public record ApproveBookingRequest(
            @Size(max = 500)
            String remarks
    ) {}

    public record RejectBookingRequest(
            @NotBlank(message = "Rejection reason is mandatory")
            @Size(min = 5, max = 500, message = "Rejection reason must be between 5 and 500 characters")
            String reason
    ) {}

    public record BookedSlotDto(
            LocalTime startTime,
            LocalTime endTime,
            BookingStatus status
    ) {}
}
