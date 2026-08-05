package com.example.service.rule;

import com.example.dto.GameLogDto;
import com.example.entity.Alert;
import com.example.entity.AlertLevel;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

// --- REGLE 4 : RATIO DE HEADSHOTS (aimbot) ---
// Format : "headshot:true". Suspect si > 80% headshot sur les 10 derniers tirs — WARNING (pas CRITICAL,
// un excellent joueur peut légitimement viser haut).
@Component
public class HeadshotRatioRule implements DetectionRule {

    private static final int HEADSHOT_WINDOW_SIZE = 10;
    private static final double SUSPICIOUS_HEADSHOT_RATIO = 0.8;

    // Nombre max de joueurs suivis simultanément — au-delà, l'entrée la moins récemment utilisée est
    // évincée (LinkedHashMap en mode accès + removeEldestEntry) pour éviter une fuite mémoire non
    // bornée. Pas besoin de dépendance externe (Caffeine) pour ce besoin simple.
    private static final int MAX_TRACKED_PLAYERS = 5000;

    // Fenêtre glissante en mémoire des derniers tirs par joueur (true = headshot) — pas persistée entre
    // redémarrages, suffisant pour la démo. En prod : table dédiée ou store type Redis.
    private final Map<String, Deque<Boolean>> headshotHistory =
        Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Deque<Boolean>> eldest) {
                return size() > MAX_TRACKED_PLAYERS;
            }
        });

    @Override
    public Optional<Alert> check(GameLogDto log, Map<String, String> metadata) {
        String headshotValue = metadata.get("headshot");
        if (headshotValue == null) {
            return Optional.empty();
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
                    return Optional.of(buildAlert(log.getPlayerId(), AlertLevel.WARNING,
                        String.format("Ratio de headshots suspect (%.0f%% sur les %d derniers tirs)",
                            ratio * 100, HEADSHOT_WINDOW_SIZE)));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public String getRuleName() {
        return "aimbot_suspicion";
    }
}
