package org.example.catalog_service.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.catalog_service.entity.Product;
import org.example.catalog_service.repository.ProductRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventConsumer {

    private final ProductRepository productRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OrderEventConsumer(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @KafkaListener(topics = "orders.uploaded", groupId = "catalog-group")
    public void consumeOrderEvent(String orderJson) {
        System.out.println("📦 [catalog-service] Received order event from Kafka: " + orderJson);

        try {
            JsonNode orderNode = objectMapper.readTree(orderJson);
            String itemsRaw = orderNode.get("items").asText();

            if (itemsRaw == null || itemsRaw.isBlank()) {
                System.out.println("No items to process for this order.");
                return;
            }

            JsonNode itemsArray = objectMapper.readTree(itemsRaw);

            for (JsonNode item : itemsArray) {
                String productCode = item.get("productCode").asText();
                int quantity = item.get("quantity").asInt();

                Product product = productRepository.findByCode(productCode).orElse(null);
                if (product == null) {
                    System.err.println("⚠️ Product not found: " + productCode);
                    continue;
                }

                int currentStock = product.getStockTheoretical() != null ? product.getStockTheoretical() : 0;
                int newStock = Math.max(0, currentStock - quantity);
                product.setStockTheoretical(newStock);
                productRepository.save(product);

                System.out.println("📉 [catalog-service] Stock updated for " + productCode + ": " + currentStock + " -> " + newStock);
            }
        } catch (Exception e) {
            System.err.println("Failed to process order event for stock update: " + e.getMessage());
        }
    }
}