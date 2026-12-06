package com.findit.findit.service;

import com.findit.findit.entity.AuditEntityType;
import com.findit.findit.entity.AuditLog;
import com.findit.findit.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void record(AuditEntityType entityType, Long entityId, String action,
                       String fromStatus, String toStatus, Long actorId, String note) {
        AuditLog log = new AuditLog();
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setAction(action);
        log.setFromStatus(fromStatus);
        log.setToStatus(toStatus);
        log.setActorId(actorId);
        log.setNote(note != null && note.length() > 500 ? note.substring(0, 500) : note);
        auditLogRepository.save(log);
    }
}
