package com.risknet.service;

import com.risknet.entity.AuditLog;
import com.risknet.repository.AuditLogRepository;
import com.risknet.repository.InvestigationCaseRepository;
import com.risknet.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final InvestigationCaseRepository caseRepository;

    public AuditService(
            AuditLogRepository auditLogRepository,
            InvestigationCaseRepository caseRepository) {
        this.auditLogRepository = auditLogRepository;
        this.caseRepository = caseRepository;
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getAuditLogsByCaseId(UUID caseId) {
        if (!caseRepository.existsById(caseId)) {
            throw new ResourceNotFoundException(
                    "Investigation case not found: " + caseId);
        }

        return auditLogRepository
                .findByCaseIdOrderByActionTimestampAsc(caseId);
    }
}