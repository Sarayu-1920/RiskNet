package com.risknet.service;

import com.risknet.entity.Alert;
import com.risknet.exception.ValidationException;
import com.risknet.repository.AlertRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class AlertService {

    private static final int MAX_ROWS = 500;
    private static final Set<String> STATUSES =
            Set.of("OPEN", "IN_PROGRESS", "CLOSED", "ESCALATED");
    private static final Set<String> RISK_LEVELS =
            Set.of("LOW", "MEDIUM", "HIGH", "CRITICAL");

    private final AlertRepository alertRepository;

    public AlertService(AlertRepository alertRepository) {
        this.alertRepository = alertRepository;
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
}