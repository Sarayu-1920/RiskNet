package com.risknet.service;

import com.risknet.entity.Applicant;
import com.risknet.exception.ResourceNotFoundException;
import com.risknet.repository.ApplicantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.risknet.exception.ValidationException;
import com.risknet.entity.RiskAssessment;
import com.risknet.repository.RiskAssessmentRepository;

import java.util.UUID;

@Service
public class ApplicantService {

    private final ApplicantRepository applicantRepository;

    private final RiskAssessmentRepository riskAssessmentRepository;

    public ApplicantService(ApplicantRepository applicantRepository,
                            RiskAssessmentRepository riskAssessmentRepository) {
        this.applicantRepository = applicantRepository;
        this.riskAssessmentRepository = riskAssessmentRepository;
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

    @Transactional(readOnly = true)
    public Applicant getApplicant(String id) {
        String value = id == null ? "" : id.trim();

        if (value.matches("(?i)APP\\d+")) {
            String externalId = value.toUpperCase();
            return applicantRepository.findByApplicantExternalId(externalId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Applicant not found: " + externalId));
        }

        UUID uuid;
        try {
            uuid = UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw new ValidationException(
                    "Invalid applicant ID. Use a UUID or an ID like APP00000001");
        }
        return getApplicantById(uuid);
    }

    @Transactional(readOnly = true)
    public RiskAssessment getRisk(String id) {
        Applicant applicant = getApplicant(id);
        return riskAssessmentRepository.findByApplicantId(applicant.getApplicantId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Risk assessment not found for applicant: " + applicant.getApplicantId()));
    }
}