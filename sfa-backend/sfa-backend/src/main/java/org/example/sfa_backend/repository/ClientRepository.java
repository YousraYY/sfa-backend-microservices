package org.example.sfa_backend.repository;

import org.example.sfa_backend.entity.Client;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClientRepository extends JpaRepository<Client, String> {
    List<Client> findByAssignedTo(String username);
    Optional<Client> findByName(String name);
    List<Client> findByZone(String zone);
    Page<Client> findByAssignedTo(String username, Pageable pageable);
    @Query("SELECT c FROM Client c WHERE c.assignedTo = :username")
    List<Client> findAllByUsername(@Param("username") String username);
}