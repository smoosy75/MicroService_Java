package com.example.controller;

import org.springframework.web.bind.annotation.*;
import com.example.dto.BanRequestDto;
import com.example.dto.BanResultDto;
import com.example.dto.EnrichedAlertDto;
import com.example.service.PilotageService;

import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/pilotage")
public class PilotageController {

    private final PilotageService pilotageService;

    public PilotageController(PilotageService pilotageService) {
        this.pilotageService = pilotageService;
    }

    @GetMapping("/alerts")
    public List<EnrichedAlertDto> getDashboardAlerts() {
        return pilotageService.getEnrichedAlerts();
    }

    @PostMapping("/ban")
    public BanResultDto banPlayer(@Valid @RequestBody BanRequestDto banRequest) {
        // Orchestration séquentielle : la sanction est sauvegardée en base (transactionnel)
        // AVANT que le webhook réseau (best-effort) ne soit appelé, pour ne jamais retenir
        // une connexion HikariCP pendant l'appel HTTP sortant.
        pilotageService.saveSanction(banRequest);
        boolean webhookNotified = pilotageService.notifyGameServer(banRequest);
        return new BanResultDto(true, webhookNotified);
    }
}
