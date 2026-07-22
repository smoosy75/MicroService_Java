package com.example.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.dao.AlertDao;
import com.example.dto.GameLogDto; // On réutilise le DTO d'ingestion
import com.example.entity.Alert;

import java.util.HashMap;
import java.util.Map;

@Service
public class DetectionService {

    private static final int KNIFE_MAX_RANGE_METERS = 5;

    private final AlertDao alertDao;

    public DetectionService(AlertDao alertDao) {
        this.alertDao = alertDao;
    }

    @Transactional
    public void analyzeLog(GameLogDto log) {
        Map<String, String> metadata = parseMetadata(log.getMetadata());

        // --- REGLE 1 : CHECK WEAPON RANGE ---
        // Le format des métadonnées est "weapon:RIFLE,distance:25" (paires clé:valeur séparées par des virgules)
        String weapon = metadata.get("weapon");
        Integer distance = parseIntSafely(metadata.get("distance"));

        if ("KNIFE".equals(weapon) && distance != null && distance > KNIFE_MAX_RANGE_METERS) {
            createAlert(log.getPlayerId(), "CRITICAL", "Attaque au couteau impossible (Distance: " + distance + "m)");
        }

        // --- REGLE 2 : CHECK SPEED (Exemple) ---
        // Pas de champ "speed" dans les logs actuels — à ajouter côté Ingestion avant d'implémenter cette règle.
    }

    private void createAlert(String playerId, String level, String msg) {
        Alert alert = new Alert();
        alert.setRelatedPlayerId(playerId);
        alert.setLevel(level);
        alert.setMessage(msg);
        alertDao.save(alert);
        System.out.println("ALERTE DÉTECTÉE : " + msg);
    }

    /**
     * Parse les métadonnées au format "cle1:valeur1,cle2:valeur2".
     * Tolérant : ignore les paires malformées plutôt que de planter l'analyse.
     */
    private Map<String, String> parseMetadata(String meta) {
        Map<String, String> result = new HashMap<>();
        if (meta == null || meta.isBlank()) {
            return result;
        }
        for (String pair : meta.split(",")) {
            String[] parts = pair.split(":", 2);
            if (parts.length == 2) {
                result.put(parts[0].trim(), parts[1].trim());
            }
        }
        return result;
    }

    private Integer parseIntSafely(String value) {
        if (value == null) {
            return null;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}