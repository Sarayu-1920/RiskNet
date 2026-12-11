package com.risknet.service;

import com.risknet.entity.Applicant;
import com.risknet.exception.ResourceNotFoundException;
import com.risknet.repository.ApplicantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.risknet.exception.ValidationException;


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
}