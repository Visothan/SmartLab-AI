package com.smartlab.business.service;

import com.smartlab.business.entity.SystemSettings;
import com.smartlab.business.repository.SystemSettingsRepository;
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
public class EmailDispatchService {

    private static final Logger log = LoggerFactory.getLogger(EmailDispatchService.class);

    private final JavaMailSender mailSender;
    private final SystemSettingsRepository systemSettingsRepository;
    private final boolean mailEnabled;
    private final String fromAddress;

    public EmailDispatchService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            SystemSettingsRepository systemSettingsRepository,
            @Value("${smartlab.mail.enabled:false}") boolean mailEnabled,
            @Value("${spring.mail.username:}") String fromAddress) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.systemSettingsRepository = systemSettingsRepository;
        this.mailEnabled = mailEnabled;
        this.fromAddress = fromAddress;
    }

    @Async
    public void sendHtmlEmail(String to, String subject, String htmlBody) {
        if (to == null || to.isBlank()) {
            return;
        }
        boolean settingsEnabled = systemSettingsRepository.findAll().stream()
                .findFirst().map(SystemSettings::isEmailAlertsEnabled).orElse(true);
        if (!settingsEnabled) {
            log.info("Email alerts disabled in system settings; skipped dispatch to {}", to);
            return;
        }
        if (!mailEnabled || mailSender == null || fromAddress == null || fromAddress.isBlank()) {
            log.info("[MAIL-SIMULATOR] Queued email to={} subject='{}'", to, subject);
            return;
        }
        try {
            MimeMessage msg = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(msg, true, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(msg);
            log.info("Dispatched async email to={} subject='{}'", to, subject);
        } catch (Exception ex) {
            // Never log mail credentials or passwords
            log.error("Async email dispatch failed for to={} subject='{}': {}", to, subject, ex.getClass().getSimpleName());
        }
    }
}
