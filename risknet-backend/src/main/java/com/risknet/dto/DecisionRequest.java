package com.risknet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class DecisionRequest {

    @NotBlank
    @Pattern(regexp = "APPROVE|REJECT|ESCALATE|FALSE_POSITIVE",
            message = "Decision must be APPROVE, REJECT, ESCALATE, or FALSE_POSITIVE")
    private String decision;

    @Size(max = 5000)
    private String decisionReason;

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public String getDecisionReason() {
        return decisionReason;
    }

    public void setDecisionReason(String decisionReason) {
        this.decisionReason = decisionReason;
    }
}