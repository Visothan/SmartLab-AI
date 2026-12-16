package com.smartlab.auth.service;

import com.smartlab.auth.entity.OtpPurpose;
import com.smartlab.auth.entity.OtpVerification;
import com.smartlab.auth.entity.User;
import com.smartlab.auth.entity.UserStatus;
import com.smartlab.auth.exception.BusinessRuleException;
import com.smartlab.auth.exception.RateLimitException;
import com.smartlab.auth.exception.ResourceNotFoundException;
import com.smartlab.auth.repository.OtpVerificationRepository;
import com.smartlab.auth.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class OtpService {

    private static final Logger log = LoggerFactory.getLogger(OtpService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OtpVerificationRepository otpRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final long expirationMinutes;
    private final int maxAttempts;
    private final int rateLimitMaxRequests;
    private final long rateLimitWindowMinutes;

    public OtpService(
            OtpVerificationRepository otpRepository,
            UserRepository userRepository,
            EmailService emailService,
            @Value("${smartlab.otp.expiration-minutes:10}") long expirationMinutes,
            @Value("${smartlab.otp.max-attempts:5}") int maxAttempts,
            @Value("${smartlab.otp.rate-limit-max-requests:3}") int rateLimitMaxRequests,
            @Value("${smartlab.otp.rate-limit-window-minutes:5}") long rateLimitWindowMinutes) {
        this.otpRepository = otpRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.expirationMinutes = expirationMinutes;
        this.maxAttempts = maxAttempts;
        this.rateLimitMaxRequests = rateLimitMaxRequests;
        this.rateLimitWindowMinutes = rateLimitWindowMinutes;
    }

    @Transactional
    public void sendOtp(String email, OtpPurpose purpose) {
        OtpPurpose resolvedPurpose = purpose != null ? purpose : OtpPurpose.ACTIVATION;
        String normalizedEmail = email.trim().toLowerCase();

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("No user found for email: " + normalizedEmail));

        Instant windowStart = Instant.now().minus(rateLimitWindowMinutes, ChronoUnit.MINUTES);
        long recentRequests = otpRepository.countByEmailIgnoreCaseAndCreatedAtAfter(normalizedEmail, windowStart);
        if (recentRequests >= rateLimitMaxRequests) {
            throw new RateLimitException("Too many OTP requests. Please wait before requesting another code.");
        }

        // Invalidate any prior unused OTP of the same purpose to enforce single active token
        otpRepository.findTopByEmailIgnoreCaseAndPurposeAndVerifiedFalseOrderByCreatedAtDesc(normalizedEmail, resolvedPurpose)
                .ifPresent(existing -> {
                    existing.setVerified(true);
                    otpRepository.save(existing);
                });

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));

        OtpVerification otp = new OtpVerification();
        otp.setUser(user);
        otp.setEmail(user.getEmail());
        otp.setOtpCode(code);
        otp.setPurpose(resolvedPurpose);
        otp.setExpiresAt(Instant.now().plus(expirationMinutes, ChronoUnit.MINUTES));
        otp.setVerified(false);
        otp.setAttempts(0);

        otpRepository.save(otp);
        emailService.sendOtpEmail(user.getEmail(), user.getName(), code, resolvedPurpose.name());
        log.info("Issued OTP for email={} purpose={}", user.getEmail(), resolvedPurpose);
    }

    @Transactional
    public void verifyOtp(String email, String otpCode, OtpPurpose purpose) {
        OtpPurpose resolvedPurpose = purpose != null ? purpose : OtpPurpose.ACTIVATION;
        User user = validateAndConsumeOtp(email, otpCode, resolvedPurpose);

        user.setEmailVerified(true);
        if (resolvedPurpose == OtpPurpose.ACTIVATION && user.getStatus() == UserStatus.PENDING) {
            user.setStatus(UserStatus.ACTIVE);
        }
        userRepository.save(user);
        log.info("Verified OTP for email={} purpose={}", user.getEmail(), resolvedPurpose);
    }

    @Transactional
    public User validateAndConsumeOtp(String email, String otpCode, OtpPurpose purpose) {
        String normalizedEmail = email.trim().toLowerCase();
        OtpVerification otp = otpRepository
                .findTopByEmailIgnoreCaseAndPurposeOrderByCreatedAtDesc(normalizedEmail, purpose)
                .orElseThrow(() -> new BusinessRuleException("No active OTP found. Please request a new OTP."));

        if (otp.isVerified()) {
            throw new BusinessRuleException("OTP has already been used. Please request a new OTP.");
        }

        if (otp.getExpiresAt().isBefore(Instant.now())) {
            throw new BusinessRuleException("OTP has expired. Please request a new OTP.");
        }

        if (otp.getAttempts() >= maxAttempts) {
            throw new BusinessRuleException("Maximum OTP verification attempts exceeded.");
        }

        if (!otp.getOtpCode().equals(otpCode)) {
            otp.setAttempts(otp.getAttempts() + 1);
            otpRepository.save(otp);
            throw new BusinessRuleException("Invalid OTP code");
        }

        otp.setVerified(true);
        otpRepository.save(otp);

        return userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
