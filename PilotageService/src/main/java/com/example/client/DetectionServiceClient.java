package com.example.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import com.example.dto.RemoteAlertDto;

import java.util.List;

/**
 * Client dédié aux appels vers DetectionService (endpoints /internal/**).
 * Encapsule l'URL, le header d'authentification interne, le timeout (porté par le
 * RestTemplate injecté) et la gestion d'erreur, pour que PilotageService reste
 * un simple orchestrateur.
 */
@Component
public class DetectionServiceClient {

    private static final Logger log = LoggerFactory.getLogger(DetectionServiceClient.class);
    private static final String INTERNAL_API_KEY_HEADER = "X-Internal-Api-Key";

    private final RestTemplate restTemplate;
    private final String detectionServiceUrl;
    private final String internalApiKey;

    public DetectionServiceClient(
            RestTemplate restTemplate,
            @Value("${detection.service.url}") String detectionServiceUrl,
            @Value("${internal.api.key}") String internalApiKey) {
        this.restTemplate = restTemplate;
        this.detectionServiceUrl = detectionServiceUrl;
        this.internalApiKey = internalApiKey;
    }

    /**
     * Récupère les alertes brutes depuis DetectionService. Retourne une liste vide
     * (au lieu de propager l'exception) si le service est injoignable, pour que le
     * dashboard reste consultable même en cas de panne partielle.
     */
    public List<RemoteAlertDto> fetchAlerts() {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set(INTERNAL_API_KEY_HEADER, internalApiKey);
            ResponseEntity<RemoteAlertDto[]> response = restTemplate.exchange(
                    detectionServiceUrl + "/internal/alerts",
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    RemoteAlertDto[].class);

            RemoteAlertDto[] body = response.getBody();
            return body != null ? List.of(body) : List.of();
        } catch (Exception e) {
            log.error("Service Detection injoignable pour récupérer les alertes : {}", e.getMessage());
            return List.of();
        }
    }
}
