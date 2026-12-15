
package com.risknet.service;

import com.risknet.dto.DecisionRequest;
import com.risknet.entity.Alert;
import com.risknet.entity.AnalystDecision;
import com.risknet.entity.AuditLog;
import com.risknet.entity.InvestigationCase;
import com.risknet.exception.ResourceNotFoundException;
import com.risknet.exception.ValidationException;
import com.risknet.repository.AlertRepository;
import com.risknet.repository.AuditLogRepository;
import com.risknet.repository.InvestigationCaseRepository;
import com.risknet.repository.AnalystDecisionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.risknet.exception.ConflictException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import java.util.List;
import java.util.Set;

@Service
public class CaseService {

    private final AlertRepository alertRepository;
    private final InvestigationCaseRepository caseRepository;
    private final AuditLogRepository auditLogRepository;
    private final Clock clock;
    private final AnalystDecisionRepository decisionRepository;

    public CaseService(
            AlertRepository alertRepository,
            InvestigationCaseRepository caseRepository,
            AuditLogRepository auditLogRepository,
            Clock clock, AnalystDecisionRepository decisionRepository) {
        this.alertRepository = alertRepository;
        this.caseRepository = caseRepository;
        this.auditLogRepository = auditLogRepository;
        this.clock = clock;
        this.decisionRepository = decisionRepository;
    }

    @Transactional
    public InvestigationCase createCase(UUID alertId, String assignedAnalyst) {

        if (assignedAnalyst == null || assignedAnalyst.isBlank()) {
            throw new ValidationException("Assigned analyst is required");
        }

        assignedAnalyst = assignedAnalyst.trim();

        Alert alert = alertRepository.findById(alertId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Alert not found: " + alertId));

        if (caseRepository.findByAlertId(alertId).isPresent()) {
            throw new ConflictException("A case already exists for this alert");
        }

        LocalDateTime now = LocalDateTime.now(clock);

        InvestigationCase investigationCase = new InvestigationCase();
        investigationCase.setCaseId(UUID.randomUUID());
        investigationCase.setAlertId(alertId);
        investigationCase.setAssignedAnalyst(assignedAnalyst);
        investigationCase.setStatus("OPEN");
        investigationCase.setPriority(getPriority(alert.getRiskLevel()));
        investigationCase.setOpenedAt(now);
        investigationCase.setClosedAt(null);
        investigationCase.setRemarks(null);

        InvestigationCase savedCase = caseRepository.save(investigationCase);

        alert.setStatus("IN_PROGRESS");
        alertRepository.save(alert);

        AuditLog audit = new AuditLog();
        audit.setAuditId(UUID.randomUUID());
        audit.setApplicantId(alert.getApplicantId());
        audit.setAlertId(alertId);
        audit.setCaseId(savedCase.getCaseId());
        audit.setAction("CASE_CREATED");
        audit.setPerformedBy(assignedAnalyst);
        audit.setActionTimestamp(now);
        audit.setDetails("Investigation case created for alert " + alertId);

        auditLogRepository.save(audit);

        return savedCase;
    }

    @Transactional(readOnly = true)
    public InvestigationCase getCaseById(UUID caseId) {
        return caseRepository.findById(caseId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Case not found: " + caseId));
    }

    private String getPriority(String riskLevel) {
        if (riskLevel == null) {
            return "MEDIUM";
        }

        return switch (riskLevel.trim().toUpperCase(Locale.ROOT)) {
            case "CRITICAL" -> "URGENT";
            case "HIGH" -> "HIGH";
            case "MEDIUM" -> "MEDIUM";
            case "LOW" -> "LOW";
            default -> "MEDIUM";
        };
    }

    @Transactional
    public InvestigationCase submitDecision(UUID caseId, DecisionRequest request) {

        InvestigationCase investigationCase = caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));

        if ("CLOSED".equalsIgnoreCase(investigationCase.getStatus())) {
            throw new ConflictException("A decision has already been submitted for this case");
        }

        String decisionValue = request.getDecision().trim().toUpperCase();
        String performer = (request.getPerformedBy() == null || request.getPerformedBy().isBlank())
                ? investigationCase.getAssignedAnalyst()
                : request.getPerformedBy().trim();

        LocalDateTime now = LocalDateTime.now(clock);

        AnalystDecision decision = new AnalystDecision();
        decision.setDecisionId(UUID.randomUUID());
        decision.setInvestigationCase(investigationCase);
        decision.setAnalystName(performer);
        decision.setDecision(decisionValue);
        decision.setDecisionReason(request.getRemarks());
        decision.setDecidedAt(now);

        AnalystDecision savedDecision = decisionRepository.save(decision);

        investigationCase.setRemarks(request.getRemarks());
        investigationCase.setStatus("CLOSED");
        investigationCase.setClosedAt(now);
        caseRepository.save(investigationCase);

        Alert alert = alertRepository.findById(investigationCase.getAlertId())
                .orElseThrow(() -> new ResourceNotFoundException("Alert not found"));

        alert.setStatus("ESCALATE".equals(decisionValue) ? "ESCALATED" : "CLOSED");

        if ("FALSE_POSITIVE".equals(decisionValue)) {
            alert.setIsFalsePositive(true);
        }

        alertRepository.save(alert);

        AuditLog audit = new AuditLog();
        audit.setAuditId(UUID.randomUUID());
        audit.setApplicantId(alert.getApplicantId());
        audit.setAlertId(alert.getAlertId());
        audit.setCaseId(investigationCase.getCaseId());
        audit.setDecisionId(savedDecision.getDecisionId());
        audit.setAction("DECISION_RECORDED");
        audit.setPerformedBy(performer);
        audit.setActionTimestamp(LocalDateTime.now(clock));
        audit.setDetails("Decision: " + decisionValue
                + ". Reason: " + request.getRemarks());

        auditLogRepository.save(audit);

        return investigationCase;
    }

    @Transactional(readOnly = true)
    public List<InvestigationCase> listCases(String status, UUID alertId) {
        String s = null;
        if (status != null && !status.isBlank()) {
            s = status.trim();
            if (!Set.of("OPEN", "IN_PROGRESS", "CLOSED").contains(s)) {
                throw new ValidationException("Invalid status: " + s);
            }
        }

        if (alertId != null) {
            final String wanted = s;
            return caseRepository.findByAlertId(alertId).stream()
                    .filter(c -> wanted == null || wanted.equals(c.getStatus()))
                    .toList();
        }

        Pageable page = PageRequest.of(0, 100,
                Sort.by(Sort.Order.desc("openedAt"), Sort.Order.asc("caseId")));

        return s == null
                ? caseRepository.findAll(page).getContent()
                : caseRepository.findByStatus(s, page);
    }
}
