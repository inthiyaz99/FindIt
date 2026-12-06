package com.findit.findit.repository;

import com.findit.findit.entity.AuditEntityType;
import com.findit.findit.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(AuditEntityType entityType, Long entityId);
    List<AuditLog> findTop20ByOrderByCreatedAtDesc();
}
