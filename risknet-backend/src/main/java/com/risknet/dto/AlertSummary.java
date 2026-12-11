package com.risknet.dto;

import java.math.BigDecimal;
import java.util.Map;

public record AlertSummary(
        long totalAlerts,
        Map<String, Long> byStatus,
        Map<String, Long> byRiskLevel,
        BigDecimal highestRiskScore) {
}