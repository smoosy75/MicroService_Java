package com.example.controller;

import org.springframework.web.bind.annotation.*;
import com.example.dao.AlertDao;
import com.example.dto.GameLogDto;
import com.example.entity.Alert;
import com.example.service.DetectionService;

import java.util.List;

@RestController
@RequestMapping("/internal") // URL interne
public class InternalDetectionController {

    private final DetectionService detectionService;
    private final AlertDao alertDao;

    public InternalDetectionController(DetectionService detectionService, AlertDao alertDao) {
        this.detectionService = detectionService;
        this.alertDao = alertDao;
    }

    // Ce endpoint sera appelé par le Microservice 2 (Ingestion)
    @PostMapping("/analysis")
    public void analyzeIncomingLog(@RequestBody GameLogDto logDto) {
        System.out.println(">>> ANALYZER : Reçu un log de l'Ingestion. Analyse en cours...");
        detectionService.analyzeLog(logDto);
    }

    // Appelé par PilotageService pour construire le dashboard — Detection reste seul propriétaire de ses données d'alertes
    @GetMapping("/alerts")
    public List<Alert> getCriticalAlerts() {
        return alertDao.findCriticalAlerts();
    }
}