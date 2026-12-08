package com.risknet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class DecisionRequest {

    @Pattern(regexp = "CLEAR|ESCALATE|REPORT_SUSPICIOUS|FALSE_POSITIVE",
            message = "Decision must be CLEAR, ESCALATE, REPORT_SUSPICIOUS or FALSE_POSITIVE")

    @NotBlank(message = "Decision is required")
    private String decision;

    @NotBlank(message = "Remarks are required")
    @Size(min = 10, max = 5000, message = "Remarks must be between 10 and 5000 characters")
    private String remarks;


    private String performedBy;

    // Getters and setters

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public String getPerformedBy() {
        return performedBy;
    }

    public void setPerformedBy(String performedBy) {
        this.performedBy = performedBy;
    }
}