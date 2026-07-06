package org.example.catalog_service.repository;

import org.example.catalog_service.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, String> {
    Optional<Product> findByCode(String code);
    List<Product> findByCategory(String category);
    List<Product> findByIsActiveTrue();
    List<Product> findByNameContainingIgnoreCase(String name);
    List<Product> findByUpdatedAtAfter(java.time.LocalDateTime date);
}