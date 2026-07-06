package org.example.sfa_backend.service;

import org.example.sfa_backend.entity.Client;
import org.example.sfa_backend.repository.ClientRepository;
import org.example.sfa_backend.repository.OrderRepository;
import org.springframework.stereotype.Service;
import java.util.List;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class RfmService {

    private final OrderRepository orderRepository;
    private final ClientRepository clientRepository;

    public RfmService(OrderRepository orderRepository, ClientRepository clientRepository) {
        this.orderRepository = orderRepository;
        this.clientRepository = clientRepository;
    }

    public List<Map<String, Object>> getSegmentation(String username) {
        List<Object[]> data = orderRepository.getRFMData(username);
        Map<String, Client> clientMap = new HashMap<>();
        clientRepository.findByAssignedTo(username).forEach(c -> clientMap.put(c.getId(), c));

        List<Map<String, Object>> result = new ArrayList<>();

        for (Object[] row : data) {
            String clientId = (String) row[0];
            long frequency = (Long) row[1];
            double monetary = (Double) row[2];
            LocalDateTime lastOrder = (LocalDateTime) row[3];
            long recency = ChronoUnit.DAYS.between(lastOrder, LocalDateTime.now());

            // Score: 1-5 (5 = best)
            int rScore = recency <= 7 ? 5 : recency <= 30 ? 4 : recency <= 90 ? 3 : recency <= 180 ? 2 : 1;
            int fScore = frequency >= 10 ? 5 : frequency >= 5 ? 4 : frequency >= 3 ? 3 : frequency >= 2 ? 2 : 1;
            int mScore = monetary >= 50000 ? 5 : monetary >= 20000 ? 4 : monetary >= 10000 ? 3 : monetary >= 5000 ? 2 : 1;

            int totalScore = rScore + fScore + mScore;

            String segment;
            if (totalScore >= 12) segment = "VIP";
            else if (totalScore >= 9) segment = "FIDÈLE";
            else if (totalScore >= 6) segment = "RÉGULIER";
            else if (totalScore >= 3) segment = "OCCASIONNEL";
            else segment = "INACTIF";

            Client client = clientMap.get(clientId);

            result.add(Map.of(
                    "client_id", clientId,
                    "client_name", client != null ? client.getName() : "Inconnu",
                    "recency_days", recency,
                    "frequency", frequency,
                    "monetary", monetary,
                    "rfm_score", totalScore,
                    "segment", segment
            ));
        }

        result.sort((a, b) -> Integer.compare((int) b.get("rfm_score"), (int) a.get("rfm_score")));
        return result;
    }
}