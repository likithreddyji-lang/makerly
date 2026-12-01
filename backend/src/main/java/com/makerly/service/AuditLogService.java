package com.makerly.service;

import com.makerly.entity.AuditLog;
import com.makerly.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records sensitive admin actions in the audit_logs table.
 */
@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void log(Long adminUserId, String action, String targetType, Long targetId, String details) {
        AuditLog entry = new AuditLog();
        entry.setAdminUserId(adminUserId);
        entry.setAction(action);
        entry.setTargetType(targetType);
        entry.setTargetId(targetId);
        entry.setDetails(details);
        auditLogRepository.save(entry);
    }
}
