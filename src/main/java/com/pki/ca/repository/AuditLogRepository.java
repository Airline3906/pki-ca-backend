package com.pki.ca.repository;

import com.pki.ca.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findTop20ByOrderByTimeDesc();

    List<AuditLog> findTop500ByOrderByTimeDesc();
}
