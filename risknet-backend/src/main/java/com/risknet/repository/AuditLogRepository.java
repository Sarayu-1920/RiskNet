package com.risknet.repository;

import com.risknet.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {
    List<AuditLog> findByCaseIdOrderByActionTimestampAsc(UUID caseId);
}