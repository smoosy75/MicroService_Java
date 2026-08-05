package com.example.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * Client dédié au webhook de notification du serveur de jeu lors d'un ban.
 * Pas de serveur de jeu réel dans ce repo (système externe simulé) : cet appel
 * est best-effort, ce client se contente de signaler le succès/échec à l'appelant
 * sans jamais lever d'exception.
 */
@Component
public class GameServerWebhookClient {

    private static final Logger log = LoggerFactory.getLogger(GameServerWebhookClient.class);

    private final RestTemplate restTemplate;
    private final String gameServerWebhookUrl;

    public GameServerWebhookClient(
            RestTemplate restTemplate,
            @Value("${game.server.webhook.url}") String gameServerWebhookUrl) {
        this.restTemplate = restTemplate;
        this.gameServerWebhookUrl = gameServerWebhookUrl;
    }

    /**
     * Notifie le serveur de jeu d'un ban.
     *
     * @return true si le webhook a été notifié avec succès, false sinon (l'échec est déjà loggé).
     */
    public boolean notifyBan(String playerId, String reason) {
        try {
            restTemplate.postForObject(
                    gameServerWebhookUrl,
                    Map.of("playerId", playerId, "reason", reason),
                    Void.class);
            log.info("Webhook de ban envoyé pour le joueur {}", playerId);
            return true;
        } catch (Exception e) {
            log.error("Webhook de ban injoignable pour le joueur {} — sanction déjà enregistrée. {}",
                    playerId, e.getMessage());
            return false;
        }
    }
}
