package org.example.sfa_backend.config;

import org.example.sfa_backend.entity.Client;
import org.example.sfa_backend.entity.Order;
import org.example.sfa_backend.repository.ClientRepository;
import org.example.sfa_backend.repository.OrderRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initDatabase(ClientRepository clientRepository,
                                   OrderRepository orderRepository) {
        return args -> {
            if (clientRepository.count() == 0) {
                // Create clients
                Client client1 = new Client("Client Alpha", "123 Rue Hassan II, Casablanca",
                        "M. Bennani", "+212 6 12 34 56 78", "bennani@alpha.ma",
                        "Casablanca Nord", "ahmed");
                Client client2 = new Client("Client Beta", "45 Avenue Mohammed V, Casablanca",
                        "Mme. El Amrani", "+212 6 98 76 54 32", "elamrani@beta.ma",
                        "Casablanca Nord", "ahmed");
                Client client3 = new Client("Client Gamma", "78 Bd Zerktouni, Casablanca",
                        "M. Ouazzani", "+212 6 55 44 33 22", "ouazzani@gamma.ma",
                        "Casablanca Sud", "ahmed");
                Client client4 = new Client("Client Delta", "12 Rue d'Agadir, Mohammedia",
                        "Mme. Tazi", "+212 6 11 22 33 44", "tazi@delta.ma",
                        "Mohammedia", "ahmed");

                clientRepository.save(client1);
                clientRepository.save(client2);
                clientRepository.save(client3);
                clientRepository.save(client4);

                // Create orders
                Order order1 = new Order(client1.getId(), "ahmed", 15000.00, "CONFIRMED",
                        "[{\"product\":\"PRD-001\",\"quantity\":10,\"price\":1500}]", "Commande urgente");
                order1.setSyncStatus("SYNCED");

                Order order2 = new Order(client2.getId(), "ahmed", 8500.00, "CONFIRMED",
                        "[{\"product\":\"PRD-002\",\"quantity\":5,\"price\":1700}]", null);
                order2.setSyncStatus("SYNCED");

                Order order3 = new Order(client3.getId(), "ahmed", 22000.00, "PENDING",
                        "[{\"product\":\"PRD-003\",\"quantity\":20,\"price\":1100}]", "En attente");
                order3.setSyncStatus("PENDING_SYNC");

                orderRepository.save(order1);
                orderRepository.save(order2);
                orderRepository.save(order3);

                System.out.println("✅ Database seeded with " + clientRepository.count() + " clients and " + orderRepository.count() + " orders");
            }
        };
    }
}