package com.smartlab.business.service;

import com.smartlab.business.dto.NotificationAuditDtos.*;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.entity.ContactMessage;
import com.smartlab.business.entity.SystemSettings;
import com.smartlab.business.exception.ResourceNotFoundException;
import com.smartlab.business.repository.ContactMessageRepository;
import com.smartlab.business.repository.SystemSettingsRepository;
import com.smartlab.business.security.UserPrincipal;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class ContactSettingsService {

    private final ContactMessageRepository contactRepository;
    private final SystemSettingsRepository settingsRepository;
    private final EmailDispatchService emailDispatchService;
    private final AuditLogService auditLogService;

    public ContactSettingsService(
            ContactMessageRepository contactRepository,
            SystemSettingsRepository settingsRepository,
            EmailDispatchService emailDispatchService,
            AuditLogService auditLogService) {
        this.contactRepository = contactRepository;
        this.settingsRepository = settingsRepository;
        this.emailDispatchService = emailDispatchService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public ContactMessageDto submitContact(CreateContactMessageRequest request) {
        ContactMessage msg = new ContactMessage();
        msg.setName(request.name().trim());
        msg.setEmail(request.email().trim().toLowerCase());
        msg.setSubject(request.subject().trim());
        msg.setMessage(request.message().trim());
        msg.setCategory(request.category() != null && !request.category().isBlank()
                ? request.category().trim() : "General Inquiry");
        return toDto(contactRepository.save(msg));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ContactMessageDto> listMessages(boolean unreadOnly, boolean starredOnly, String search, Pageable pageable) {
        return PagedResponse.from(contactRepository.search(unreadOnly, starredOnly, search, pageable), this::toDto);
    }

    @Transactional
    public ContactMessageDto toggleStar(Long id) {
        ContactMessage msg = findContact(id);
        msg.setStarred(!msg.isStarred());
        return toDto(contactRepository.save(msg));
    }

    @Transactional
    public ContactMessageDto markRead(Long id) {
        ContactMessage msg = findContact(id);
        msg.setRead(true);
        return toDto(contactRepository.save(msg));
    }

    @Transactional
    public ContactMessageDto reply(Long id, ReplyContactRequest request, UserPrincipal actor) {
        ContactMessage msg = findContact(id);
        msg.setReplyMessage(request.replyMessage().trim());
        msg.setRepliedAt(Instant.now());
        msg.setRead(true);
        ContactMessage saved = contactRepository.save(msg);

        emailDispatchService.sendHtmlEmail(
                saved.getEmail(),
                "Re: " + saved.getSubject() + " - SmartLab AI Support",
                "<p>Hello " + saved.getName() + ",</p><p>" + saved.getReplyMessage() + "</p>"
        );
        auditLogService.record(actor, "REPLY_CONTACT", "CONTACT_MESSAGE", saved.getId(), "Replied to " + saved.getEmail());
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public SystemSettingsDto getSettings() {
        SystemSettings settings = settingsRepository.findAll().stream().findFirst()
                .orElseGet(() -> {
                    SystemSettings defaults = new SystemSettings();
                    defaults.setInstitutionName("Karpagam College of Engineering - SmartLab AI");
                    return settingsRepository.save(defaults);
                });
        return toSettingsDto(settings);
    }

    @Transactional
    public SystemSettingsDto updateSettings(UpdateSystemSettingsRequest request, UserPrincipal actor) {
        SystemSettings settings = settingsRepository.findAll().stream().findFirst().orElseGet(SystemSettings::new);
        settings.setInstitutionName(request.institutionName().trim());
        settings.setOperatingHoursStart(request.operatingHoursStart().trim());
        settings.setOperatingHoursEnd(request.operatingHoursEnd().trim());
        settings.setMaxBookingHours(request.maxBookingHours());
        settings.setEmailAlertsEnabled(request.emailAlertsEnabled());
        settings.setSmsSimulatorEnabled(request.smsSimulatorEnabled());

        SystemSettings saved = settingsRepository.save(settings);
        auditLogService.record(actor, "UPDATE_SETTINGS", "SYSTEM_SETTINGS", saved.getId(), "Updated system settings");
        return toSettingsDto(saved);
    }

    private ContactMessage findContact(Long id) {
        return contactRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contact message not found: " + id));
    }

    private ContactMessageDto toDto(ContactMessage c) {
        return new ContactMessageDto(
                c.getId(), c.getName(), c.getEmail(), c.getSubject(), c.getMessage(),
                c.getCategory(), c.isRead(), c.isStarred(), c.getReplyMessage(), c.getRepliedAt(), c.getCreatedAt()
        );
    }

    private SystemSettingsDto toSettingsDto(SystemSettings s) {
        return new SystemSettingsDto(
                s.getId(), s.getInstitutionName(), s.getOperatingHoursStart(),
                s.getOperatingHoursEnd(), s.getMaxBookingHours(),
                s.isEmailAlertsEnabled(), s.isSmsSimulatorEnabled(), s.getUpdatedAt()
        );
    }
}
