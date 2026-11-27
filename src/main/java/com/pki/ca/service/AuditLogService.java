package com.pki.ca.service;

import com.pki.ca.entity.AuditLog;
import com.pki.ca.repository.AuditLogRepository;
import com.pki.ca.security.SecurityUtils;
import org.springframework.stereotype.Service;

@Service
public class AuditLogService {
    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void log(String action, String result) {
        AuditLog log = new AuditLog();
        log.setOperator(SecurityUtils.currentUsername());
        log.setAction(action);
        log.setResult(result);
        auditLogRepository.save(log);
    }
}
