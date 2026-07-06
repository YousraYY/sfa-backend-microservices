package org.example.sfa_backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> credentials) {
        try {
            //String tokenUrl = "http://192.168.1.142:8080/realms/sfa-realm/protocol/openid-connect/token";
            String tokenUrl = "http://localhost:8180/realms/sfa-realm/protocol/openid-connect/token";

            String body = "client_id=sfa-mobile" +
                    "&username=" + credentials.get("username") +
                    "&password=" + credentials.get("password") +
                    "&grant_type=password";

            RestTemplate restTemplate = new RestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            HttpEntity<String> request = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(tokenUrl, request, String.class);

            return ResponseEntity.ok(response.getBody());
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid credentials"));
        }
    }

    @Operation(summary = "Refresh JWT token", description = "Utilise le refresh token pour obtenir un nouveau access token")
    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(@RequestBody Map<String, String> body) {
        try {
            String tokenUrl = "http://192.168.1.142:8080/realms/sfa-realm/protocol/openid-connect/token";

            String formBody = "client_id=sfa-mobile" +
                    "&grant_type=refresh_token" +
                    "&refresh_token=" + body.get("refresh_token");

            RestTemplate restTemplate = new RestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            HttpEntity<String> request = new HttpEntity<>(formBody, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(tokenUrl, request, String.class);

            return ResponseEntity.ok(response.getBody());
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("error", "Token refresh failed"));
        }
    }

}