
package com.risknet.controller;

import com.risknet.entity.InvestigationCase;
import com.risknet.service.CaseService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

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
}
