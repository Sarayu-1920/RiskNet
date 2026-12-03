package com.risknet.controller;

import com.risknet.entity.Alert;
import com.risknet.service.AlertService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    public List<Alert> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String riskLevel) {
        return alertService.getAlerts(status, riskLevel);
    }
}