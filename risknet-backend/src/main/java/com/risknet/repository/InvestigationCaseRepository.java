package com.risknet.repository;

import com.risknet.entity.InvestigationCase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface InvestigationCaseRepository
        extends JpaRepository<InvestigationCase, UUID> {

    Optional<InvestigationCase> findByAlertId(UUID alertId);
}