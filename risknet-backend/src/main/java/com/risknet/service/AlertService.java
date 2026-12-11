
package com.risknet.service;

import com.risknet.entity.Alert;
import com.risknet.entity.AuditLog;
import com.risknet.entity.InvestigationCase;
import com.risknet.exception.ResourceNotFoundException;
import com.risknet.exception.ValidationException;
import com.risknet.repository.AlertRepository;
import com.risknet.repository.AuditLogRepository;
import com.risknet.repository.InvestigationCaseRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.risknet.dto.AlertSummary;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AlertService {

    private static final int MAX_ROWS = 500;

    private static final Set<String> STATUSES =
            Set.of("OPEN", "IN_PROGRESS", "CLOSED", "ESCALATED");

    private static final Set<String> RISK_LEVELS =
            Set.of("LOW", "MEDIUM", "HIGH", "CRITICAL");

    private final AlertRepository alertRepository;
    private final InvestigationCaseRepository caseRepository;
    private final AuditLogRepository auditLogRepository;
    private final Clock clock;

    public AlertService(
            AlertRepository alertRepository,
            InvestigationCaseRepository caseRepository,
            AuditLogRepository auditLogRepository,
            Clock clock) {
        this.alertRepository = alertRepository;
        this.caseRepository = caseRepository;
        this.auditLogRepository = auditLogRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Alert> getAlerts(String status, String riskLevel) {
        String s = clean(status, STATUSES, "status");
        String r = clean(riskLevel, RISK_LEVELS, "riskLevel");

        Pageable page = PageRequest.of(0, MAX_ROWS,
                Sort.by(Sort.Order.desc("riskScore"), Sort.Order.asc("alertId")));

        if (s != null && r != null) {
            return alertRepository.findByStatusAndRiskLevel(s, r, page);
        }
        if (s != null) {
            return alertRepository.findByStatus(s, page);
        }
        if (r != null) {
            return alertRepository.findByRiskLevel(r, page);
        }
        return alertRepository.findAll(page).getContent();
    }

    @Transactional(readOnly = true)
    public Alert getAlertById(UUID id) {
        return alertRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Alert not found: " + id));
    }

    @Transactional
    public Alert updateAlertStatus(UUID id, String newStatus) {
        String status = clean(newStatus, STATUSES, "status");
        if (status == null) {
            throw new ValidationException("status is required");
        }
        Alert alert = alertRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Alert not found: " + id));

        String oldStatus = alert.getStatus();

        if (status.equals(oldStatus)) {
            return alert;
        }

        alert.setStatus(status);
        alertRepository.save(alert);

        InvestigationCase investigationCase =
                caseRepository.findByAlertId(id).orElse(null);

        AuditLog audit = new AuditLog();
        audit.setAuditId(UUID.randomUUID());
        audit.setApplicantId(alert.getApplicantId());
        audit.setAlertId(alert.getAlertId());
        audit.setAction("ALERT_STATUS_CHANGED");
        audit.setPerformedBy(
                investigationCase != null
                        && investigationCase.getAssignedAnalyst() != null
                        && !investigationCase.getAssignedAnalyst().isBlank()
                        ? investigationCase.getAssignedAnalyst()
                        : "system"
        );
        audit.setActionTimestamp(LocalDateTime.now(clock));
        audit.setDetails("Alert status changed from "
                + oldStatus + " to " + status);

        if (investigationCase != null) {
            audit.setCaseId(investigationCase.getCaseId());
        }

        auditLogRepository.save(audit);

        return alert;
    }

    private String clean(String value, Set<String> allowed, String name) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String v = value.trim();

        if (!allowed.contains(v)) {
            throw new ValidationException("Invalid " + name + ": " + v);
        }

        return v;
    }

    @Transactional(readOnly = true)
    public AlertSummary getSummary() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (String s : List.of("OPEN", "IN_PROGRESS", "CLOSED", "ESCALATED")) {
            byStatus.put(s, 0L);
        }
        for (Object[] row : alertRepository.countByStatus()) {
            if (row[0] != null) {
                byStatus.put((String) row[0], (Long) row[1]);
            }
        }

        Map<String, Long> byRiskLevel = new LinkedHashMap<>();
        for (String r : List.of("LOW", "MEDIUM", "HIGH", "CRITICAL")) {
            byRiskLevel.put(r, 0L);
        }
        for (Object[] row : alertRepository.countByRiskLevel()) {
            if (row[0] != null) {
                byRiskLevel.put((String) row[0], (Long) row[1]);
            }
        }

        BigDecimal highest = alertRepository.findMaxRiskScore();
        return new AlertSummary(alertRepository.count(), byStatus, byRiskLevel, highest);
    }
}
