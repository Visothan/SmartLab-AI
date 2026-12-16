package com.smartlab.auth.service;

import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final boolean mailEnabled;
    private final String fromAddress;

    public EmailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${smartlab.mail.enabled:false}") boolean mailEnabled,
            @Value("${spring.mail.username:noreply@smartlab.local}") String fromAddress) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.mailEnabled = mailEnabled;
        this.fromAddress = fromAddress;
    }

    @Async
    public void sendOtpEmail(String toEmail, String userName, String otpCode, String purpose) {
        if (!mailEnabled || mailSender == null || fromAddress.isBlank()) {
            // Never log OTP values, passwords, or secrets
            log.info("[MAIL-SIMULATOR] OTP email queued for recipient={} purpose={}", toEmail, purpose);
            return;
        }
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(toEmail);
            helper.setSubject("SmartLab AI - Verification Code (" + purpose + ")");
            helper.setText(buildOtpHtml(userName, otpCode, purpose), true);
            mailSender.send(mimeMessage);
            log.info("OTP email dispatched asynchronously to recipient={} purpose={}", toEmail, purpose);
        } catch (Exception ex) {
            log.error("Failed to dispatch OTP email to recipient={}: {}", toEmail, ex.getMessage());
        }
    }

    private String buildOtpHtml(String name, String otpCode, String purpose) {
        return """
                <div style="font-family:Arial,sans-serif;max-width:560px;margin:0 auto;padding:24px;background:#0f172a;color:#e2e8f0;border-radius:12px;">
                  <h2 style="color:#f97316;margin-top:0;">SmartLab AI Verification</h2>
                  <p>Hello %s,</p>
                  <p>Your one-time verification code for <strong>%s</strong> is:</p>
                  <div style="font-size:28px;font-weight:bold;letter-spacing:6px;padding:14px 20px;background:#1e293b;color:#38bdf8;border-radius:8px;text-align:center;margin:18px 0;">
                    %s
                  </div>
                  <p style="font-size:13px;color:#94a3b8;">This code expires in 10 minutes and can only be used once.</p>
                </div>
                """.formatted(name != null ? name : "User", purpose, otpCode);
    }
}
