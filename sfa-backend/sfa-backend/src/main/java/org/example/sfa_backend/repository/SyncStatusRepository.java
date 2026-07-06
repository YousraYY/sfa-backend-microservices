package org.example.sfa_backend.repository;

import org.example.sfa_backend.entity.SyncStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SyncStatusRepository extends JpaRepository<SyncStatus, String> {
    Optional<SyncStatus> findByUsername(String username);
}