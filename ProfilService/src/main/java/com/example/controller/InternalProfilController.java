package com.example.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.dto.ProfilDto;
import com.example.service.ProfilService;

// Appelé par PilotageService pour enrichir les alertes — même pattern que /internal sur DetectionService.
// Protégé par InternalApiKeyFilter (header X-Internal-Api-Key), pas par JWT utilisateur.
@RestController
@RequestMapping("/internal/profils")
public class InternalProfilController {

    private final ProfilService profilService;

    public InternalProfilController(ProfilService profilService) {
        this.profilService = profilService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProfilDto> getById(@PathVariable Long id) {
        return ResponseEntity.of(profilService.getProfil(id));
    }
}
