package com.example.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import com.example.dao.PilotageDao;
import com.example.dto.BanRequestDto;
import com.example.dto.EnrichedAlertDto;
import com.example.dto.PlayerProfileDto;
import com.example.dto.RemoteAlertDto;
import com.example.entity.Sanction;

import io.micrometer.core.instrument.MeterRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class PilotageService {

    private final PilotageDao pilotageDao;
    private final RestTemplate restTemplate;
    private final MeterRegistry meterRegistry;

    @Value("${profil.service.url}")
    private String profilServiceUrl;

    @Value("${detection.service.url}")
    private String detectionServiceUrl;

    @Value("${game.server.webhook.url}")
    private String gameServerWebhookUrl;

    public PilotageService(PilotageDao pilotageDao, MeterRegistry meterRegistry) {
        this.pilotageDao = pilotageDao;
        this.meterRegistry = meterRegistry;
        this.restTemplate = new RestTemplate(); // Pour appeler les autres services (Detection, Profil, Jeu)
    }

    /**
     * Récupère les alertes depuis DetectionService (chaque service reste propriétaire de ses données)
     * et va chercher les pseudos dans le service Profil.
     */
    public List<EnrichedAlertDto> getEnrichedAlerts() {
        List<RemoteAlertDto> rawAlerts;
        try {
            RemoteAlertDto[] response = restTemplate.getForObject(
                detectionServiceUrl + "/internal/alerts", RemoteAlertDto[].class);
            rawAlerts = response != null ? List.of(response) : List.of();
        } catch (Exception e) {
            System.err.println("ERREUR : Service Detection injoignable pour récupérer les alertes. " + e.getMessage());
            return List.of();
        }

        List<EnrichedAlertDto> result = new ArrayList<>();

        for (RemoteAlertDto alert : rawAlerts) {
            EnrichedAlertDto dto = new EnrichedAlertDto();
            dto.setLevel(alert.getLevel());
            dto.setMessage(alert.getMessage());
            dto.setDate(alert.getDetectedAt());

            // Conversion String -> Long pour l'ID
            try {
                Long pId = Long.parseLong(alert.getRelatedPlayerId());
                dto.setPlayerId(pId);

                // --- APPEL EXTERNE VERS SERVICE PROFIL (endpoint interne, pas de JWT à relayer) ---
                String profilUrl = profilServiceUrl + "/internal/profils/" + pId;
                try {
                    PlayerProfileDto profile = restTemplate.getForObject(profilUrl, PlayerProfileDto.class);
                    dto.setPlayerName(profile != null ? profile.getName() : "Inconnu");
                } catch (HttpClientErrorException.NotFound e) {
                    dto.setPlayerName("Joueur inconnu (id " + pId + ")");
                } catch (Exception e) {
                    dto.setPlayerName("Service Profil injoignable");
                }

            } catch (NumberFormatException e) {
                dto.setPlayerName("ID Invalide");
            }

            result.add(dto);
        }
        return result;
    }

    /**
     * Exécute le bannissement
     */
    @Transactional
    public String executeBan(BanRequestDto request) {
        // 1. Sauvegarde en base (Audit)
        Sanction sanction = new Sanction();
        sanction.setPlayerId(request.getPlayerId());
        sanction.setReason(request.getReason());
        sanction.setAdminUser(request.getAdminUsername());

        pilotageDao.saveSanction(sanction);
        meterRegistry.counter("sentinel_bans_total").increment();

        // 2. Appel Webhook vers le serveur de jeu — le ban reste valide (étape 1) même si ce best-effort échoue
        try {
            restTemplate.postForObject(
                gameServerWebhookUrl,
                Map.of("playerId", request.getPlayerId(), "reason", request.getReason()),
                Void.class
            );
            System.out.println(">>> PILOTAGE : Webhook de ban envoyé pour " + request.getPlayerId());
        } catch (Exception e) {
            System.err.println("ERREUR : Webhook de ban injoignable pour " + request.getPlayerId() + " — sanction déjà enregistrée. " + e.getMessage());
        }

        return "SUCCESS";
    }
}
