package com.risknet.repository;

import com.risknet.entity.AnalystDecision;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface AnalystDecisionRepository extends JpaRepository<AnalystDecision, UUID> {
}