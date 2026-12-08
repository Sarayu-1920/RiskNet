
package com.risknet.controller;

import com.risknet.entity.InvestigationCase;
import com.risknet.exception.ValidationException;
import com.risknet.service.CaseService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

import com.risknet.dto.DecisionRequest;
import com.risknet.entity.AnalystDecision;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

@RestController
@RequestMapping("/api/cases")
public class CaseController {

    private final CaseService caseService;

    public CaseController(CaseService caseService) {
        this.caseService = caseService;
    }

    @PostMapping
    public InvestigationCase createCase(
            @RequestBody Map<String, String> request) {

        String alertIdValue = request.get("alertId");
        if (alertIdValue == null || alertIdValue.isBlank()) {
            throw new ValidationException("alertId is required");
        }

        UUID alertId = UUID.fromString(alertIdValue);

        return caseService.createCase(
                alertId,
                request.get("assignedAnalyst")
        );
    }

    @GetMapping("/{id}")
    public InvestigationCase getCase(@PathVariable UUID id) {
        return caseService.getCaseById(id);
    }

    @PutMapping("/{id}/decision")
    public InvestigationCase submitDecision(
            @PathVariable UUID id,
            @Valid @RequestBody DecisionRequest request) {
        return caseService.submitDecision(id, request);
    }
}
