package com.smartlab.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartlab.auth.dto.*;
import com.smartlab.auth.entity.OtpPurpose;
import com.smartlab.auth.entity.OtpVerification;
import com.smartlab.auth.entity.User;
import com.smartlab.auth.entity.UserRole;
import com.smartlab.auth.repository.OtpVerificationRepository;
import com.smartlab.auth.repository.RefreshTokenRepository;
import com.smartlab.auth.repository.UserRepository;
import com.smartlab.auth.security.JwtTokenProvider;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthSecurityTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private OtpVerificationRepository otpRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void cleanDb() {
        refreshTokenRepository.deleteAll();
        otpRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void test1_validLogin_issuesJwtWithRequiredClaims_andSupportsRefreshAndLogout() throws Exception {
        registerAndActivateStudent("arun@smartlab.com", "student123");

        String resp = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("arun@smartlab.com", "student123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.data.role").value("STUDENT"))
                .andExpect(jsonPath("$.data.departmentId").value(1))
                .andExpect(jsonPath("$.data.departmentCode").value("CSE"))
                .andReturn().getResponse().getContentAsString();

        JsonNode data = objectMapper.readTree(resp).path("data");
        String accessToken = data.path("token").asText();
        String refreshToken = data.path("refreshToken").asText();

        Claims claims = jwtTokenProvider.parseClaims(accessToken);
        assertThat(claims.get("userId", Number.class)).isNotNull();
        assertThat(claims.get("email", String.class)).isEqualTo("arun@smartlab.com");
        assertThat(claims.get("role", String.class)).isEqualTo("STUDENT");
        assertThat(claims.get("departmentId", Number.class).longValue()).isEqualTo(1L);
        assertThat(claims.get("departmentCode", String.class)).isEqualTo("CSE");

        // Refresh token rotation invalidates old refresh token
        String refreshResp = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(refreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        String rotatedRefresh = objectMapper.readTree(refreshResp).path("data").path("refreshToken").asText();
        assertThat(rotatedRefresh).isNotEqualTo(refreshToken);

        // Old refresh token is rejected after rotation
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(refreshToken))))
                .andExpect(status().isUnauthorized());

        // Logout revokes active refresh tokens
        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(rotatedRefresh))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void test2_invalidPassword_returns401() throws Exception {
        registerAndActivateStudent("arun2@smartlab.com", "student123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("arun2@smartlab.com", "wrongPass!"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void test3_invalidOtp_isRejected_andSingleUseEnforced() throws Exception {
        RegisterRequest req = new RegisterRequest(
                "Otp User", "otpuser@kce.ac.in", "student123", UserRole.STUDENT, 1L, "CSE");
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        // Wrong OTP fails
        mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new OtpVerifyRequest("otpuser@kce.ac.in", "000000", OtpPurpose.ACTIVATION))))
                .andExpect(status().isBadRequest());

        OtpVerification stored = otpRepository
                .findTopByEmailIgnoreCaseAndPurposeOrderByCreatedAtDesc("otpuser@kce.ac.in", OtpPurpose.ACTIVATION)
                .orElseThrow();
        String validCode = stored.getOtpCode();

        // Valid OTP activates once
        mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new OtpVerifyRequest("otpuser@kce.ac.in", validCode, OtpPurpose.ACTIVATION))))
                .andExpect(status().isOk());

        // Reusing same OTP is rejected (single-use)
        mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new OtpVerifyRequest("otpuser@kce.ac.in", validCode, OtpPurpose.ACTIVATION))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void test4_expiredOtp_isRejected_andPasswordResetWorks() throws Exception {
        registerAndActivateStudent("resetuser@kce.ac.in", "oldPass123");

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ForgotPasswordRequest("resetuser@kce.ac.in"))))
                .andExpect(status().isOk());

        OtpVerification otp = otpRepository
                .findTopByEmailIgnoreCaseAndPurposeOrderByCreatedAtDesc("resetuser@kce.ac.in", OtpPurpose.PASSWORD_RESET)
                .orElseThrow();

        // Force expiry and test rejection
        otp.setExpiresAt(Instant.now().minus(1, ChronoUnit.MINUTES));
        otpRepository.save(otp);

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ResetPasswordRequest("resetuser@kce.ac.in", otp.getOtpCode(), "newPass123"))))
                .andExpect(status().isBadRequest());

        // Request fresh reset OTP and complete reset
        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ForgotPasswordRequest("resetuser@kce.ac.in"))))
                .andExpect(status().isOk());

        OtpVerification freshOtp = otpRepository
                .findTopByEmailIgnoreCaseAndPurposeOrderByCreatedAtDesc("resetuser@kce.ac.in", OtpPurpose.PASSWORD_RESET)
                .orElseThrow();

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ResetPasswordRequest("resetuser@kce.ac.in", freshOtp.getOtpCode(), "newPass123"))))
                .andExpect(status().isOk());

        // Login succeeds with new password and fails with old password
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("resetuser@kce.ac.in", "oldPass123"))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("resetuser@kce.ac.in", "newPass123"))))
                .andExpect(status().isOk());
    }

    @Test
    void test5and6_missingOrTamperedJwt_onProtectedAuthRoute_returns401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer invalid.tampered.jwt.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void otpRateLimiting_returns429AfterLimitExceeded() throws Exception {
        registerAndActivateStudent("ratelimit@kce.ac.in", "student123");

        for (int i = 0; i < 2; i++) {
            mockMvc.perform(post("/api/auth/otp/send")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new OtpSendRequest("ratelimit@kce.ac.in", OtpPurpose.LOGIN_2FA))))
                    .andExpect(status().isOk());
        }

        // 4th total OTP (1 from register + 2 above + this one) exceeds max 3 in 5 min window
        mockMvc.perform(post("/api/auth/otp/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new OtpSendRequest("ratelimit@kce.ac.in", OtpPurpose.LOGIN_2FA))))
                .andExpect(status().isTooManyRequests());
    }

    private void registerAndActivateStudent(String email, String password) throws Exception {
        RegisterRequest req = new RegisterRequest(
                "Test Student", email, password, UserRole.STUDENT, 1L, "CSE");
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        OtpVerification otp = otpRepository
                .findTopByEmailIgnoreCaseAndPurposeOrderByCreatedAtDesc(email, OtpPurpose.ACTIVATION)
                .orElseThrow();

        mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new OtpVerifyRequest(email, otp.getOtpCode(), OtpPurpose.ACTIVATION))))
                .andExpect(status().isOk());

        User u = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertThat(u.isEmailVerified()).isTrue();
    }
}
