package com.risknet.repository;

import com.risknet.entity.Alert;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface AlertRepository extends JpaRepository<Alert, UUID> {

    List<Alert> findByStatus(String status, Pageable pageable);

    List<Alert> findByRiskLevel(String riskLevel, Pageable pageable);

    List<Alert> findByStatusAndRiskLevel(String status, String riskLevel, Pageable pageable);

    @Query("select a.status, count(a) from Alert a group by a.status")
    List<Object[]> countByStatus();

    @Query("select a.riskLevel, count(a) from Alert a group by a.riskLevel")
    List<Object[]> countByRiskLevel();

    @Query("select max(a.riskScore) from Alert a")
    BigDecimal findMaxRiskScore();
}