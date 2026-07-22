package com.example.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.dto.ProfilDto;
import com.example.service.ProfilService;

@RestController
@RequestMapping("/api/profils")
public class ProfilController {

    private final ProfilService profilService;

    public ProfilController(ProfilService profilService) {
        this.profilService = profilService;
    }

    @PostMapping
    public ProfilDto create(@RequestBody ProfilDto profilDto) {
        return profilService.saveProfil(profilDto);
    }

    // Appelé par PilotageService pour enrichir les alertes avec le pseudo du joueur
    @GetMapping("/{id}")
    public ResponseEntity<ProfilDto> getById(@PathVariable Long id) {
        ProfilDto profil = profilService.getProfil(id);
        return profil != null ? ResponseEntity.ok(profil) : ResponseEntity.notFound().build();
    }
}
