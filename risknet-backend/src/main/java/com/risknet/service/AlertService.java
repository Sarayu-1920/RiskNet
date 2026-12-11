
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
import com.risknet.dto.AlertResponse;
import com.risknet.entity.Applicant;
import com.risknet.exception.ResourceNotFoundException;
import com.risknet.repository.ApplicantRepository;
import java.util.UUID;
import java.util.stream.Collectors;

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
    private final ApplicantRepository applicantRepository;

    public AlertService(
            AlertRepository alertRepository,
            InvestigationCaseRepository caseRepository,
            AuditLogRepository auditLogRepository,
            Clock clock,
            ApplicantRepository applicantRepository) {
        this.alertRepository = alertRepository;
        this.caseRepository = caseRepository;
        this.auditLogRepository = auditLogRepository;
        this.applicantRepository = applicantRepository;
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

    @Transactional(readOnly = true)
    public List<AlertResponse> getAlertResponses(String status, String riskLevel) {
        return toResponses(getAlerts(status, riskLevel));
    }

    @Transactional(readOnly = true)
    public AlertResponse getAlertResponse(UUID id) {
        Alert alert = alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alert not found: " + id));
        return toResponses(List.of(alert)).get(0);
    }

    private List<AlertResponse> toResponses(List<Alert> alerts) {
        Set<UUID> ids = alerts.stream()
                .map(Alert::getApplicantId)
                .collect(Collectors.toSet());

        Map<UUID, Applicant> applicants = applicantRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Applicant::getApplicantId, a -> a));

        return alerts.stream().map(a -> {
            Applicant p = applicants.get(a.getApplicantId());
            return new AlertResponse(
                    a.getAlertId(),
                    a.getApplicantId(),
                    p == null ? null : p.getName(),
                    p == null ? null : p.getApplicantExternalId(),
                    a.getRiskScore(),
                    a.getRiskLevel(),
                    a.getAlertType(),
                    a.getIsFalsePositive(),
                    a.getStatus(),
                    a.getGeneratedAt());
        }).toList();
    }
}
