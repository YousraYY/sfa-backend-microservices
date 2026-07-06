package org.example.catalog_service.controller;

import org.example.catalog_service.entity.Product;
import org.example.catalog_service.repository.ProductRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/catalog")
public class CatalogController {

    private final ProductRepository productRepository;

    public CatalogController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    // Get all active products (for mobile catalog download)
    @GetMapping("/products")
    @PreAuthorize("hasAnyRole('COMMERCIAL', 'MANAGER')")
    public List<Product> getAllProducts() {
        return productRepository.findByIsActiveTrue();
    }

    // Get a single product
    @GetMapping("/products/{id}")
    @PreAuthorize("hasAnyRole('COMMERCIAL', 'MANAGER')")
    public ResponseEntity<Product> getProduct(@PathVariable String id) {
        return productRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Search products by name
    @GetMapping("/products/search")
    @PreAuthorize("hasAnyRole('COMMERCIAL', 'MANAGER')")
    public List<Product> searchProducts(@RequestParam String query) {
        return productRepository.findByNameContainingIgnoreCase(query);
    }

    // Get products by category
    @GetMapping("/products/category/{category}")
    @PreAuthorize("hasAnyRole('COMMERCIAL', 'MANAGER')")
    public List<Product> getByCategory(@PathVariable String category) {
        return productRepository.findByCategory(category);
    }

    // Get products updated since a timestamp (for offline sync)
    @GetMapping("/products/updates")
    @PreAuthorize("hasAnyRole('COMMERCIAL', 'MANAGER')")
    public Map<String, Object> getUpdatedProducts(@RequestParam String since) {
        LocalDateTime sinceDate = LocalDateTime.parse(since);
        List<Product> updatedProducts = productRepository.findByUpdatedAtAfter(sinceDate);
        return Map.of(
                "server_timestamp", LocalDateTime.now().toString(),
                "count", updatedProducts.size(),
                "products", updatedProducts
        );
    }

    // Get all categories
    @GetMapping("/categories")
    @PreAuthorize("hasAnyRole('COMMERCIAL', 'MANAGER')")
    public List<String> getCategories() {
        return productRepository.findByIsActiveTrue()
                .stream()
                .map(Product::getCategory)
                .distinct()
                .sorted()
                .toList();
    }

    // MANAGER ONLY: Add a product
    @PostMapping("/products")
    @PreAuthorize("hasRole('MANAGER')")
    public Product addProduct(@RequestBody Product product) {
        return productRepository.save(product);
    }

    // MANAGER ONLY: Update a product
    @PutMapping("/products/{id}")
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<Product> updateProduct(@PathVariable String id, @RequestBody Product updated) {
        return productRepository.findById(id)
                .map(product -> {
                    product.setName(updated.getName());
                    product.setDescription(updated.getDescription());
                    product.setPrice(updated.getPrice());
                    product.setStockTheoretical(updated.getStockTheoretical());
                    product.setCategory(updated.getCategory());
                    product.setImageUrl(updated.getImageUrl());
                    product.setIsActive(updated.getIsActive());
                    return ResponseEntity.ok(productRepository.save(product));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // MANAGER ONLY: Deactivate a product (soft delete)
    @DeleteMapping("/products/{id}")
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<Map<String, String>> deactivateProduct(@PathVariable String id) {
        return productRepository.findById(id)
                .map(product -> {
                    product.setIsActive(false);
                    productRepository.save(product);
                    return ResponseEntity.ok(Map.of("message", "Product deactivated", "id", id));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // Catalog summary (for dashboard)
    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('COMMERCIAL', 'MANAGER')")
    public Map<String, Object> getCatalogSummary() {
        List<Product> active = productRepository.findByIsActiveTrue();
        return Map.of(
                "total_products", active.size(),
                "categories", active.stream().map(Product::getCategory).distinct().count(),
                "average_price", active.stream().mapToDouble(Product::getPrice).average().orElse(0)
        );
    }
}