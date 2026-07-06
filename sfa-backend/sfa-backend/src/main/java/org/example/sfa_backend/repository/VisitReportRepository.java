package org.example.sfa_backend.repository;

import org.example.sfa_backend.entity.VisitReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VisitReportRepository extends JpaRepository<VisitReport, String> {
    List<VisitReport> findByCommercialUsername(String username);
    List<VisitReport> findByClientId(String clientId);
    List<VisitReport> findBySyncStatus(String syncStatus);
    VisitReport findByLocalId(String localId);
}