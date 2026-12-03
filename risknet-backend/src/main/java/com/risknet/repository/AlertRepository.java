package com.risknet.repository;

import com.risknet.entity.Alert;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AlertRepository extends JpaRepository<Alert, UUID> {

    List<Alert> findByStatus(String status, Pageable pageable);

    List<Alert> findByRiskLevel(String riskLevel, Pageable pageable);

    List<Alert> findByStatusAndRiskLevel(String status, String riskLevel, Pageable pageable);
}