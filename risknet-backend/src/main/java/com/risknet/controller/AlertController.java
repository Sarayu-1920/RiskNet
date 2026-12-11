
package com.risknet.controller;

import com.risknet.entity.Alert;
import com.risknet.service.AlertService;
import org.springframework.web.bind.annotation.*;
import com.risknet.dto.AlertSummary;
import java.util.UUID;
import java.util.List;
import java.util.Map;
import com.risknet.dto.AlertResponse;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    public List<AlertResponse> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String riskLevel) {
        return alertService.getAlertResponses(status, riskLevel);
    }

    @GetMapping("/{id}")
    public AlertResponse getById(@PathVariable java.util.UUID id) {
        return alertService.getAlertResponse(id);
    }

    @PutMapping("/{id}/status")
    public Alert updateStatus(
            @PathVariable UUID id,
            @RequestBody Map<String, String> request) {

        return alertService.updateAlertStatus(
                id, request.get("status"));
    }

    @GetMapping("/summary")
    public AlertSummary summary() {
        return alertService.getSummary();
    }
}
