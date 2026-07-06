package org.example.sfa_backend.service;

import org.example.sfa_backend.entity.Client;
import org.example.sfa_backend.repository.ClientRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class DeduplicationService {

    private final ClientRepository clientRepository;

    public DeduplicationService(ClientRepository clientRepository) {
        this.clientRepository = clientRepository;
    }

    /**
     * Find potential duplicate clients by name similarity
     */
    public List<Map<String, Object>> findDuplicates(String username, double threshold) {
        List<Client> clients = clientRepository.findByAssignedTo(username);
        List<Map<String, Object>> duplicates = new ArrayList<>();

        for (int i = 0; i < clients.size(); i++) {
            for (int j = i + 1; j < clients.size(); j++) {
                double similarity = levenshteinSimilarity(
                        clients.get(i).getName().toLowerCase(),
                        clients.get(j).getName().toLowerCase()
                );

                if (similarity >= threshold) {
                    duplicates.add(Map.of(
                            "client_a", clients.get(i).getName(),
                            "client_b", clients.get(j).getName(),
                            "similarity", Math.round(similarity * 100) + "%",
                            "client_a_id", clients.get(i).getId(),
                            "client_b_id", clients.get(j).getId()
                    ));
                }
            }
        }

        return duplicates;
    }

    /**
     * Calculate Levenshtein distance between two strings.
     */
    private int levenshteinDistance(String a, String b) {
        int[][] dp = new int[a.length() + 1][b.length() + 1];

        for (int i = 0; i <= a.length(); i++) dp[i][0] = i;
        for (int j = 0; j <= b.length(); j++) dp[0][j] = j;

        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                dp[i][j] = Math.min(
                        Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                        dp[i - 1][j - 1] + cost
                );
            }
        }

        return dp[a.length()][b.length()];
    }

    /**
     * Convert distance to similarity percentage.
     */
    private double levenshteinSimilarity(String a, String b) {
        int maxLen = Math.max(a.length(), b.length());
        if (maxLen == 0) return 1.0;
        return 1.0 - (double) levenshteinDistance(a, b) / maxLen;
    }
}