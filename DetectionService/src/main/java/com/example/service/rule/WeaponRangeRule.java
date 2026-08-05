package com.example.service.rule;

import com.example.dto.GameLogDto;
import com.example.entity.Alert;
import com.example.entity.AlertLevel;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

// --- REGLE 1 : PORTÉE D'ARME ---
// Format : "weapon:RIFLE,distance:25"
@Component
public class WeaponRangeRule implements DetectionRule {

    private static final int KNIFE_MAX_RANGE_METERS = 5;

    @Override
    public Optional<Alert> check(GameLogDto log, Map<String, String> metadata) {
        String weapon = metadata.get("weapon");
        Integer distance = MetadataUtils.parseIntSafely(metadata.get("distance"));

        if ("KNIFE".equals(weapon) && distance != null && distance > KNIFE_MAX_RANGE_METERS) {
            return Optional.of(buildAlert(log.getPlayerId(), AlertLevel.CRITICAL,
                "Attaque au couteau impossible (Distance: " + distance + "m)"));
        }
        return Optional.empty();
    }

    @Override
    public String getRuleName() {
        return "weapon_range";
    }
}
