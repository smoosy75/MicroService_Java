package com.example.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.client.DetectionServiceClient;
import com.example.client.GameServerWebhookClient;
import com.example.client.ProfilServiceClient;
import com.example.client.ProfilServiceUnavailableException;
import com.example.dao.PilotageDao;
import com.example.dto.BanRequestDto;
import com.example.dto.EnrichedAlertDto;
import com.example.dto.PlayerProfileDto;
import com.example.dto.RemoteAlertDto;
import com.example.entity.Sanction;

import io.micrometer.core.instrument.MeterRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class PilotageService {

    private final PilotageDao pilotageDao;
    private final MeterRegistry meterRegistry;
    private final DetectionServiceClient detectionServiceClient;
    private final ProfilServiceClient profilServiceClient;
    private final GameServerWebhookClient gameServerWebhookClient;

    public PilotageService(
            PilotageDao pilotageDao,
            MeterRegistry meterRegistry,
            DetectionServiceClient detectionServiceClient,
            ProfilServiceClient profilServiceClient,
            GameServerWebhookClient gameServerWebhookClient) {
        this.pilotageDao = pilotageDao;
        this.meterRegistry = meterRegistry;
        this.detectionServiceClient = detectionServiceClient;
        this.profilServiceClient = profilServiceClient;
        this.gameServerWebhookClient = gameServerWebhookClient;
    }

    /**
     * Récupère les alertes depuis DetectionService (chaque service reste propriétaire de ses données)
     * et va chercher les pseudos dans le service Profil.
     */
    public List<EnrichedAlertDto> getEnrichedAlerts() {
        List<RemoteAlertDto> rawAlerts = detectionServiceClient.fetchAlerts();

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

                try {
                    Optional<PlayerProfileDto> profile = profilServiceClient.findProfile(pId);
                    dto.setPlayerName(profile.map(PlayerProfileDto::getName)
                            .orElse("Joueur inconnu (id " + pId + ")"));
                } catch (ProfilServiceUnavailableException e) {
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
     * Sauvegarde la sanction en base (audit). Volontairement séparé de l'appel webhook
     * ci-dessous : cette méthode transactionnelle ne fait que du travail base de données,
     * elle ne retient donc jamais une connexion HikariCP pendant un appel réseau.
     * L'appelant (PilotageController) enchaîne ensuite avec {@link #notifyGameServer}.
     */
    @Transactional
    public void saveSanction(BanRequestDto request) {
        Sanction sanction = new Sanction();
        sanction.setPlayerId(request.getPlayerId());
        sanction.setReason(request.getReason());
        sanction.setAdminUser(request.getAdminUsername());

        pilotageDao.saveSanction(sanction);
        meterRegistry.counter("sentinel_bans_total").increment();
    }

    /**
     * Notifie le serveur de jeu du ban (best-effort, hors transaction). N'est appelée
     * qu'après que la sanction a été sauvegardée avec succès ; un échec ici n'annule
     * jamais la sanction, il est simplement remonté au frontend via {@code webhookNotified}.
     */
    public boolean notifyGameServer(BanRequestDto request) {
        return gameServerWebhookClient.notifyBan(request.getPlayerId(), request.getReason());
    }
}
