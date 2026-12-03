package com.risknet.controller;

import com.risknet.entity.Applicant;
import com.risknet.service.ApplicantService;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/applicants")
public class ApplicantController {

    private final ApplicantService applicantService;

    public ApplicantController(ApplicantService applicantService) {
        this.applicantService = applicantService;
    }

    @GetMapping("/{id}")
    public Applicant getById(@PathVariable UUID id) {
        return applicantService.getApplicantById(id);
    }
}