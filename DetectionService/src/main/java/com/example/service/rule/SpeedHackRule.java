package com.example.service.rule;

import com.example.dto.GameLogDto;
import com.example.entity.Alert;
import com.example.entity.AlertLevel;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

// --- REGLE 2 : VITESSE DE DÉPLACEMENT (speed hack) ---
// Format : "speed:22.5" (m/s). Champ optionnel — ignoré si absent.
@Component
public class SpeedHackRule implements DetectionRule {

    private static final double MAX_HUMAN_SPEED_MPS = 15.0;

    @Override
    public Optional<Alert> check(GameLogDto log, Map<String, String> metadata) {
        Double speed = MetadataUtils.parseDoubleSafely(metadata.get("speed"));
        if (speed != null && speed > MAX_HUMAN_SPEED_MPS) {
            return Optional.of(buildAlert(log.getPlayerId(), AlertLevel.CRITICAL,
                String.format("Vitesse de déplacement impossible (%.1f m/s)", speed)));
        }
        return Optional.empty();
    }

    @Override
    public String getRuleName() {
        return "speed_hack";
    }
}
