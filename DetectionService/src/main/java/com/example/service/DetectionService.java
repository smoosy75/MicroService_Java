package com.example.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.dao.AlertRepository;
import com.example.dto.GameLogDto; // On réutilise le DTO d'ingestion
import com.example.entity.Alert;
import com.example.service.rule.DetectionRule;

import io.micrometer.core.instrument.MeterRegistry;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DetectionService {

    private static final Logger logger = LoggerFactory.getLogger(DetectionService.class);

    private final AlertRepository alertRepository;
    private final MeterRegistry meterRegistry;
    private final List<DetectionRule> rules;

    public DetectionService(AlertRepository alertRepository, MeterRegistry meterRegistry, List<DetectionRule> rules) {
        this.alertRepository = alertRepository;
        this.meterRegistry = meterRegistry;
        this.rules = rules;
    }

    @Transactional
    public void analyzeLog(GameLogDto log) {
        if (log.getPlayerId() == null || log.getPlayerId().isBlank()) {
            // playerId est utilisé comme clé dans des structures qui n'acceptent pas les clés null
            // (ex. HeadshotRatioRule). On rejette proprement en amont plutôt que de laisser une règle
            // planter au milieu de l'analyse.
            logger.warn("Log rejeté : playerId manquant ou vide (source={}, action={})", log.getSource(), log.getAction());
            return;
        }

        Map<String, String> metadata = parseMetadata(log.getMetadata());

        // Chaque règle est exécutée isolément : si l'une échoue, on logue et on continue avec les
        // autres plutôt que de faire échouer (et rollback) toute la transaction analyzeLog.
        for (DetectionRule rule : rules) {
            try {
                rule.check(log, metadata).ifPresent(alert -> persistAlert(alert, rule.getRuleName()));
            } catch (Exception e) {
                logger.error("Échec de la règle de détection {} pour playerId={} — poursuite avec les autres règles.",
                    rule.getClass().getSimpleName(), log.getPlayerId(), e);
            }
        }
    }

    private void persistAlert(Alert alert, String ruleName) {
        alertRepository.save(alert);

        meterRegistry.counter("sentinel_alerts_total", "rule", ruleName, "level", alert.getLevel().name()).increment();

        logger.info("ALERTE DÉTECTÉE [{}/{}] : {}", ruleName, alert.getLevel(), alert.getMessage());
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
}
