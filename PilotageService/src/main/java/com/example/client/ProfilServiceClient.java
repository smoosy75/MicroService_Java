package com.example.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import com.example.dto.PlayerProfileDto;

import java.util.Optional;

/**
 * Client dédié aux appels vers ProfilService (endpoints /internal/**).
 * Encapsule l'URL, le header d'authentification interne, le timeout (porté par le
 * RestTemplate injecté) et la gestion d'erreur, pour que PilotageService reste
 * un simple orchestrateur.
 */
@Component
public class ProfilServiceClient {

    private static final Logger log = LoggerFactory.getLogger(ProfilServiceClient.class);
    private static final String INTERNAL_API_KEY_HEADER = "X-Internal-Api-Key";

    private final RestTemplate restTemplate;
    private final String profilServiceUrl;
    private final String internalApiKey;

    public ProfilServiceClient(
            RestTemplate restTemplate,
            @Value("${profil.service.url}") String profilServiceUrl,
            @Value("${internal.api.key}") String internalApiKey) {
        this.restTemplate = restTemplate;
        this.profilServiceUrl = profilServiceUrl;
        this.internalApiKey = internalApiKey;
    }

    /**
     * Récupère le profil d'un joueur.
     *
     * @return {@code Optional.empty()} si le profil n'existe pas (404, cas légitime).
     * @throws ProfilServiceUnavailableException si le service est injoignable ou répond en erreur.
     */
    public Optional<PlayerProfileDto> findProfile(Long playerId) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set(INTERNAL_API_KEY_HEADER, internalApiKey);
            ResponseEntity<PlayerProfileDto> response = restTemplate.exchange(
                    profilServiceUrl + "/internal/profils/" + playerId,
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    PlayerProfileDto.class);
            return Optional.ofNullable(response.getBody());
        } catch (HttpClientErrorException.NotFound e) {
            log.warn("Profil introuvable pour le joueur {}", playerId);
            return Optional.empty();
        } catch (Exception e) {
            log.error("Service Profil injoignable pour le joueur {} : {}", playerId, e.getMessage());
            throw new ProfilServiceUnavailableException(playerId, e);
        }
    }
}
