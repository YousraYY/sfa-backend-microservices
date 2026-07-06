package org.example.sfa_backend.kafka;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class OrderEventProducer {

    private static final String TOPIC = "orders.uploaded";

    private final KafkaTemplate<String, String> kafkaTemplate;

    public OrderEventProducer(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendOrderEvent(String orderId, String orderJson) {
        kafkaTemplate.send(TOPIC, orderId, orderJson);
        System.out.println("Sent order event to Kafka: " + orderId);
    }
}