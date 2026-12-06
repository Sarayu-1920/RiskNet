package com.risknet.controller;

import com.risknet.entity.AuditLog;
import com.risknet.service.AuditService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping("/{caseId}")
    public List<AuditLog> getAuditLogs(@PathVariable UUID caseId) {
        return auditService.getAuditLogsByCaseId(caseId);
    }
}