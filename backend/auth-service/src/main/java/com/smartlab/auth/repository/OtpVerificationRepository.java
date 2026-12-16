package com.smartlab.auth.repository;

import com.smartlab.auth.entity.OtpPurpose;
import com.smartlab.auth.entity.OtpVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {

    Optional<OtpVerification> findTopByEmailIgnoreCaseAndPurposeAndVerifiedFalseOrderByCreatedAtDesc(
            String email, OtpPurpose purpose);

    Optional<OtpVerification> findTopByEmailIgnoreCaseAndPurposeOrderByCreatedAtDesc(
            String email, OtpPurpose purpose);

    long countByEmailIgnoreCaseAndCreatedAtAfter(String email, Instant since);
}
