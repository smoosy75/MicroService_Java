package com.example.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;
import com.example.dao.AlertRepository;
import com.example.dto.AlertResponseDto;
import com.example.dto.GameLogDto;
import com.example.entity.AlertLevel;
import com.example.service.DetectionService;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/internal") // URL interne — protégée par InternalApiKeyFilter (header X-Internal-Api-Key)
public class InternalDetectionController {

    private static final Logger logger = LoggerFactory.getLogger(InternalDetectionController.class);

    private final DetectionService detectionService;
    private final AlertRepository alertRepository;

    public InternalDetectionController(DetectionService detectionService, AlertRepository alertRepository) {
        this.detectionService = detectionService;
        this.alertRepository = alertRepository;
    }

    // Ce endpoint sera appelé par le Microservice 2 (Ingestion)
    @PostMapping("/analysis")
    public void analyzeIncomingLog(@RequestBody GameLogDto logDto) {
        logger.info(">>> ANALYZER : Reçu un log de l'Ingestion. Analyse en cours...");
        detectionService.analyzeLog(logDto);
    }

    // Appelé par PilotageService pour construire le dashboard — Detection reste seul propriétaire de ses données d'alertes
    @GetMapping("/alerts")
    public List<AlertResponseDto> getCriticalAlerts() {
        return alertRepository.findByLevelOrderByDetectedAtDesc(AlertLevel.CRITICAL).stream()
            .map(AlertResponseDto::fromEntity)
            .collect(Collectors.toList());
    }
}
