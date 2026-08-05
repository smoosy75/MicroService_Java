package com.example.service.rule;

import com.example.dto.GameLogDto;
import com.example.entity.Alert;
import com.example.entity.AlertLevel;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

// --- REGLE 3 : LIGNE DE VUE (tir à travers un mur) ---
// Format : "lineOfSight:false". Champ optionnel — ignoré si absent (on ne présume rien par défaut).
@Component
public class LineOfSightRule implements DetectionRule {

    @Override
    public Optional<Alert> check(GameLogDto log, Map<String, String> metadata) {
        String lineOfSight = metadata.get("lineOfSight");
        if ("KILL".equals(log.getAction()) && "false".equalsIgnoreCase(lineOfSight)) {
            return Optional.of(buildAlert(log.getPlayerId(), AlertLevel.CRITICAL,
                "Kill sans ligne de vue directe (tir à travers un obstacle)"));
        }
        return Optional.empty();
    }

    @Override
    public String getRuleName() {
        return "wallbang";
    }
}
