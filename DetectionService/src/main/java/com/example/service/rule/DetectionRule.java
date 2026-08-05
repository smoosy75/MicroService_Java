package com.example.service.rule;

import com.example.dto.GameLogDto;
import com.example.entity.Alert;
import com.example.entity.AlertLevel;

import java.util.Map;
import java.util.Optional;

/**
 * Une règle de détection isolée (Strategy). Chaque implémentation est un bean Spring, injecté sous
 * forme de List<DetectionRule> dans DetectionService, qui exécute chaque règle indépendamment des
 * autres (une exception dans une règle n'affecte pas les autres — voir DetectionService#analyzeLog).
 */
public interface DetectionRule {

    /**
     * Analyse le log et retourne une alerte si la règle est déclenchée, sinon Optional.empty().
     * L'alerte retournée n'est pas encore persistée : DetectionService s'occupe de la sauvegarde,
     * des métriques et du logging.
     */
    Optional<Alert> check(GameLogDto log, Map<String, String> metadata);

    /**
     * Identifiant court de la règle, utilisé comme tag de métrique (ex. "weapon_range").
     */
    String getRuleName();

    default Alert buildAlert(String playerId, AlertLevel level, String message) {
        Alert alert = new Alert();
        alert.setRelatedPlayerId(playerId);
        alert.setLevel(level);
        alert.setMessage(message);
        return alert;
    }
}
