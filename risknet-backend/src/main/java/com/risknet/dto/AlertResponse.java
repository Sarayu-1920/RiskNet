package com.risknet.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record AlertResponse(
        UUID alertId,
        UUID applicantId,
        String applicantName,
        String externalApplicantId,
        BigDecimal riskScore,
        String riskLevel,
        String alertType,
        @JsonProperty("isFalsePositive") Boolean isFalsePositive,
        String status,
        LocalDateTime generatedAt) {
}