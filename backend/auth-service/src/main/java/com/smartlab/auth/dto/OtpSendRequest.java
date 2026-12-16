package com.smartlab.auth.dto;

import com.smartlab.auth.entity.OtpPurpose;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record OtpSendRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Valid email format is required")
        String email,

        OtpPurpose purpose
) {}
