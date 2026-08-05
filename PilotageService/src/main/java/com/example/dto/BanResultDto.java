package com.example.dto;

/**
 * Résultat d'une opération de ban. Distingue explicitement la persistance de la
 * sanction (toujours faite en base, dans la transaction) de la notification du
 * serveur de jeu (best-effort, hors transaction) — pour que le frontend puisse
 * afficher un avertissement si le serveur de jeu n'a pas été notifié, au lieu
 * d'un simple "SUCCESS" trompeur en cas d'échec du webhook.
 */
public class BanResultDto {

    private final boolean sanctionSaved;
    private final boolean webhookNotified;

    public BanResultDto(boolean sanctionSaved, boolean webhookNotified) {
        this.sanctionSaved = sanctionSaved;
        this.webhookNotified = webhookNotified;
    }

    public boolean isSanctionSaved() {
        return sanctionSaved;
    }

    public boolean isWebhookNotified() {
        return webhookNotified;
    }
}
