package com.smartlab.auth.service;

import com.smartlab.auth.dto.*;
import com.smartlab.auth.entity.*;
import com.smartlab.auth.exception.*;
import com.smartlab.auth.repository.RefreshTokenRepository;
import com.smartlab.auth.repository.UserRepository;
import com.smartlab.auth.security.JwtTokenProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final OtpService otpService;
    private final long refreshExpirationMs;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            OtpService otpService,
            @Value("${smartlab.jwt.refresh-expiration-ms:604800000}") long refreshExpirationMs) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.otpService = otpService;
        this.refreshExpirationMs = refreshExpirationMs;
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            log.warn("Failed login attempt for email={}", normalizedEmail);
            throw new InvalidCredentialsException("Invalid email or password");
        }

        if (user.getStatus() == UserStatus.INACTIVE) {
            throw new BusinessRuleException("Account is deactivated. Contact System Administrator.");
        }

        if (user.getStatus() == UserStatus.PENDING || !user.isEmailVerified()) {
            throw new BusinessRuleException("Account pending OTP activation. Please verify your email.");
        }

        return issueTokensForUser(user);
    }

    @Transactional
    public UserSummaryDto register(RegisterRequest request, boolean adminProvisioning) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists: " + normalizedEmail);
        }

        if (!adminProvisioning && request.role() == UserRole.ADMIN) {
            throw new AccessDeniedException("Self-registration as ADMIN is not permitted");
        }

        if ((request.role() == UserRole.STUDENT || request.role() == UserRole.FACULTY)
                && request.departmentId() == null) {
            throw new BusinessRuleException("Department ID is required for Student and Faculty registration");
        }

        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setDepartmentId(request.departmentId());
        user.setDepartmentCode(request.departmentCode() != null ? request.departmentCode().trim().toUpperCase() : null);

        if (adminProvisioning) {
            user.setStatus(UserStatus.ACTIVE);
            user.setEmailVerified(true);
        } else {
            user.setStatus(UserStatus.PENDING);
            user.setEmailVerified(false);
        }

        User saved = userRepository.save(user);
        if (!adminProvisioning) {
            otpService.sendOtp(saved.getEmail(), OtpPurpose.ACTIVATION);
        }

        log.info("Registered user id={} email={} role={} adminProvisioned={}",
                saved.getId(), saved.getEmail(), saved.getRole(), adminProvisioning);
        return toSummary(saved);
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            otpService.sendOtp(normalizedEmail, OtpPurpose.PASSWORD_RESET);
        }
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        User user = otpService.validateAndConsumeOtp(
                request.email(), request.otpCode(), OtpPurpose.PASSWORD_RESET);

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.setEmailVerified(true);
        if (user.getStatus() == UserStatus.PENDING) {
            user.setStatus(UserStatus.ACTIVE);
        }
        userRepository.save(user);
        refreshTokenRepository.revokeAllActiveByUser(user);
        log.info("Password reset completed and refresh tokens revoked for email={}", user.getEmail());
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        RefreshToken existing = refreshTokenRepository.findByTokenAndRevokedFalse(request.refreshToken())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid or revoked refresh token"));

        if (existing.getExpiresAt().isBefore(Instant.now())) {
            existing.setRevoked(true);
            refreshTokenRepository.save(existing);
            throw new InvalidCredentialsException("Refresh token expired. Please log in again.");
        }

        existing.setRevoked(true);
        refreshTokenRepository.save(existing);

        return issueTokensForUser(existing.getUser());
    }

    @Transactional(readOnly = true)
    public UserSummaryDto getCurrentUser(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
        return toSummary(user);
    }

    @Transactional
    public void logout(String email) {
        userRepository.findByEmailIgnoreCase(email)
                .ifPresent(refreshTokenRepository::revokeAllActiveByUser);
    }

    private AuthResponse issueTokensForUser(User user) {
        refreshTokenRepository.revokeAllActiveByUser(user);

        String accessToken = jwtTokenProvider.generateAccessToken(user);
        String rawRefreshToken = UUID.randomUUID() + "-" + UUID.randomUUID();

        RefreshToken rt = new RefreshToken();
        rt.setUser(user);
        rt.setToken(rawRefreshToken);
        rt.setExpiresAt(Instant.now().plus(refreshExpirationMs, ChronoUnit.MILLIS));
        rt.setRevoked(false);
        refreshTokenRepository.save(rt);

        return new AuthResponse(
                accessToken,
                rawRefreshToken,
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getDepartmentId(),
                user.getDepartmentCode()
        );
    }

    private UserSummaryDto toSummary(User user) {
        return new UserSummaryDto(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getStatus(),
                user.getDepartmentId(),
                user.getDepartmentCode(),
                user.isEmailVerified(),
                user.getCreatedAt()
        );
    }
}
