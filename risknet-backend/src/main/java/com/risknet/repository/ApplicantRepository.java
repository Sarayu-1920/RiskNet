package com.risknet.repository;

import com.risknet.entity.Applicant;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ApplicantRepository
        extends JpaRepository<Applicant, UUID> {
    List<Applicant> findAllByApplicantExternalIdIn(
            Collection<String> externalIds
    );

}