package com.risknet.repository;

import com.risknet.entity.InvestigationCase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvestigationCaseRepository
        extends JpaRepository<InvestigationCase, UUID> {

    Optional<InvestigationCase> findByAlertId(UUID alertId);
    List<InvestigationCase> findByStatus(String status, Pageable pageable);

}