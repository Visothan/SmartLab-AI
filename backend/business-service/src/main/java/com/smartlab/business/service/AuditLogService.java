package com.smartlab.business.service;

import com.smartlab.business.dto.NotificationAuditDtos.AuditLogDto;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.entity.AuditLog;
import com.smartlab.business.repository.AuditLogRepository;
import com.smartlab.business.security.UserPrincipal;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void record(UserPrincipal actor, String action, String entityType, Long entityId, String details) {
        AuditLog logEntry = new AuditLog();
        if (actor != null) {
            logEntry.setActorUserId(actor.userId());
            logEntry.setActorEmail(actor.email());
            logEntry.setActorRole(actor.role());
            logEntry.setDepartmentId(actor.departmentId());
        }
        logEntry.setAction(action);
        logEntry.setEntityType(entityType);
        logEntry.setEntityId(entityId);
        logEntry.setDetails(details);
        auditLogRepository.save(logEntry);
    }

    @Transactional(readOnly = true)
    public PagedResponse<AuditLogDto> list(Pageable pageable) {
        return PagedResponse.from(
                auditLogRepository.findAllByOrderByCreatedAtDesc(pageable),
                this::toDto
        );
    }

    @Transactional(readOnly = true)
    public List<AuditLogDto> getHistoryForEntity(String entityType, Long entityId) {
        return auditLogRepository.findByEntityTypeAndEntityIdOrderByCreatedAtDesc(entityType, entityId)
                .stream().map(this::toDto).toList();
    }

    private AuditLogDto toDto(AuditLog a) {
        return new AuditLogDto(
                a.getId(), a.getActorUserId(), a.getActorEmail(), a.getActorRole(),
                a.getDepartmentId(), a.getAction(), a.getEntityType(), a.getEntityId(),
                a.getDetails(), a.getCreatedAt()
        );
    }
}
