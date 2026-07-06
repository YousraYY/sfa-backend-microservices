package org.example.sfa_backend.repository;

import org.example.sfa_backend.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, String> {
    List<Order> findByCommercialUsername(String username);
    List<Order> findByClientId(String clientId);
    List<Order> findBySyncStatus(String syncStatus);
    List<Order> findByCreatedAtAfter(LocalDateTime date);
    Order findByLocalId(String localId);
    @Query("SELECT o.clientId, COUNT(o), SUM(o.total), MAX(o.createdAt) " +
            "FROM Order o WHERE o.commercialUsername = :username " +
            "GROUP BY o.clientId")
    List<Object[]> getRFMData(@Param("username") String username);
    long countByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
}