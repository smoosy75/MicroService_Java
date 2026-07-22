package com.example.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.dao.AlertDao;
import com.example.dto.GameLogDto; // On réutilise le DTO d'ingestion
import com.example.entity.Alert;

import io.micrometer.core.instrument.MeterRegistry;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class DetectionService {

    private static final int KNIFE_MAX_RANGE_METERS = 5;
    private static final double MAX_HUMAN_SPEED_MPS = 15.0;
    private static final int HEADSHOT_WINDOW_SIZE = 10;
    private static final double SUSPICIOUS_HEADSHOT_RATIO = 0.8;

    private final AlertDao alertDao;
    private final MeterRegistry meterRegistry;

    // Fenêtre glissante en mémoire des derniers tirs par joueur (true = headshot) — pas persistée entre redémarrages,
    // suffisant pour la démo. En prod : table dédiée ou store type Redis.
    private final Map<String, Deque<Boolean>> headshotHistory = new ConcurrentHashMap<>();

    public DetectionService(AlertDao alertDao, MeterRegistry meterRegistry) {
        this.alertDao = alertDao;
        this.meterRegistry = meterRegistry;
    }

    @Transactional
    public void analyzeLog(GameLogDto log) {
        Map<String, String> metadata = parseMetadata(log.getMetadata());

        checkWeaponRange(log, metadata);
        checkSpeed(log, metadata);
        checkLineOfSight(log, metadata);
        checkHeadshotRatio(log, metadata);
    }

    // --- REGLE 1 : PORTÉE D'ARME ---
    // Format : "weapon:RIFLE,distance:25"
    private void checkWeaponRange(GameLogDto log, Map<String, String> metadata) {
        String weapon = metadata.get("weapon");
        Integer distance = parseIntSafely(metadata.get("distance"));

        if ("KNIFE".equals(weapon) && distance != null && distance > KNIFE_MAX_RANGE_METERS) {
            createAlert(log.getPlayerId(), "CRITICAL",
                "weapon_range", "Attaque au couteau impossible (Distance: " + distance + "m)");
        }
    }

    // --- REGLE 2 : VITESSE DE DÉPLACEMENT (speed hack) ---
    // Format : "speed:22.5" (m/s). Champ optionnel — ignoré si absent.
    private void checkSpeed(GameLogDto log, Map<String, String> metadata) {
        Double speed = parseDoubleSafely(metadata.get("speed"));
        if (speed != null && speed > MAX_HUMAN_SPEED_MPS) {
            createAlert(log.getPlayerId(), "CRITICAL",
                "speed_hack", String.format("Vitesse de déplacement impossible (%.1f m/s)", speed));
        }
    }

    // --- REGLE 3 : LIGNE DE VUE (tir à travers un mur) ---
    // Format : "lineOfSight:false". Champ optionnel — ignoré si absent (on ne présume rien par défaut).
    private void checkLineOfSight(GameLogDto log, Map<String, String> metadata) {
        String lineOfSight = metadata.get("lineOfSight");
        if ("KILL".equals(log.getAction()) && "false".equalsIgnoreCase(lineOfSight)) {
            createAlert(log.getPlayerId(), "CRITICAL",
                "wallbang", "Kill sans ligne de vue directe (tir à travers un obstacle)");
        }
    }

    // --- REGLE 4 : RATIO DE HEADSHOTS (aimbot) ---
    // Format : "headshot:true". Suspect si > 80% headshot sur les 10 derniers tirs — WARNING (pas CRITICAL,
    // un excellent joueur peut légitimement viser haut).
    private void checkHeadshotRatio(GameLogDto log, Map<String, String> metadata) {
        String headshotValue = metadata.get("headshot");
        if (headshotValue == null) {
            return;
        }
        boolean isHeadshot = "true".equalsIgnoreCase(headshotValue);

        Deque<Boolean> history = headshotHistory.computeIfAbsent(log.getPlayerId(), k -> new ArrayDeque<>());
        synchronized (history) {
            history.addLast(isHeadshot);
            if (history.size() > HEADSHOT_WINDOW_SIZE) {
                history.removeFirst();
            }
            if (history.size() == HEADSHOT_WINDOW_SIZE) {
                long headshotCount = history.stream().filter(Boolean::booleanValue).count();
                double ratio = (double) headshotCount / HEADSHOT_WINDOW_SIZE;
                if (ratio > SUSPICIOUS_HEADSHOT_RATIO) {
                    createAlert(log.getPlayerId(), "WARNING",
                        "aimbot_suspicion", String.format("Ratio de headshots suspect (%.0f%% sur les %d derniers tirs)",
                            ratio * 100, HEADSHOT_WINDOW_SIZE));
                }
            }
        }
    }

    private void createAlert(String playerId, String level, String rule, String msg) {
        Alert alert = new Alert();
        alert.setRelatedPlayerId(playerId);
        alert.setLevel(level);
        alert.setMessage(msg);
        alertDao.save(alert);

        meterRegistry.counter("sentinel_alerts_total", "rule", rule, "level", level).increment();

        System.out.println("ALERTE DÉTECTÉE [" + rule + "/" + level + "] : " + msg);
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

    private Double parseDoubleSafely(String value) {
        if (value == null) {
            return null;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
