package com.risknet.controller;

import com.risknet.entity.Applicant;
import com.risknet.service.ApplicantService;
import org.springframework.web.bind.annotation.*;
import com.risknet.entity.RiskAssessment;


@RestController
@RequestMapping("/api/applicants")
public class ApplicantController {

    private final ApplicantService applicantService;

    public ApplicantController(ApplicantService applicantService) {
        this.applicantService = applicantService;
    }

    @GetMapping("/{id}")
    public Applicant getById(@PathVariable String id) {
        return applicantService.getApplicant(id);
    }

    @GetMapping("/{id}/risk")
    public RiskAssessment getRisk(@PathVariable String id) {
        return applicantService.getRisk(id);
    }
}