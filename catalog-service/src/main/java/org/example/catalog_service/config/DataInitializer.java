package org.example.catalog_service.config;

import org.example.catalog_service.entity.Product;
import org.example.catalog_service.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initDatabase(ProductRepository productRepository) {
        return args -> {
            if (productRepository.count() == 0) {
                productRepository.save(new Product("PRD-001", "Produit Premium A",
                        "Produit haut de gamme pour professionnels", 1500.00, 100, "Premium", null));
                productRepository.save(new Product("PRD-002", "Produit Standard B",
                        "Produit qualité standard pour usage quotidien", 1700.00, 250, "Standard", null));
                productRepository.save(new Product("PRD-003", "Produit Économique C",
                        "Solution économique pour petits budgets", 1100.00, 500, "Économique", null));
                productRepository.save(new Product("PRD-004", "Accessoire D",
                        "Accessoire compatible avec produits Premium", 350.00, 300, "Accessoires", null));
                productRepository.save(new Product("PRD-005", "Accessoire E",
                        "Accessoire de rechange standard", 200.00, 400, "Accessoires", null));
                productRepository.save(new Product("PRD-006", "Pack Pro",
                        "Pack complet pour entreprises", 5000.00, 50, "Premium", null));
                productRepository.save(new Product("PRD-007", "Consommable F",
                        "Consommable jetable haute qualité", 75.00, 1000, "Consommables", null));
                productRepository.save(new Product("PRD-008", "Consommable G",
                        "Consommable économique en lot de 10", 600.00, 200, "Consommables", null));

                System.out.println("✅ catalog-service seeded with " + productRepository.count() + " products");
            }
        };
    }
}