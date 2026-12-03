package com.risknet.service;

import com.risknet.entity.Applicant;
import com.risknet.exception.ResourceNotFoundException;
import com.risknet.repository.ApplicantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ApplicantService {

    private final ApplicantRepository applicantRepository;

    public ApplicantService(ApplicantRepository applicantRepository) {
        this.applicantRepository = applicantRepository;
    }

    @Transactional(readOnly = true)
    public Applicant getApplicantById(UUID id) {
        return applicantRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Applicant not found: " + id
                        )
                );
    }
}