package com.example.controller;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.dto.ProfilDto;
import com.example.dto.RoleUpdateDto;
import com.example.service.ProfilService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/profils")
public class ProfilController {

    private final ProfilService profilService;

    public ProfilController(ProfilService profilService) {
        this.profilService = profilService;
    }

    @PostMapping
    public ProfilDto create(@Valid @RequestBody ProfilDto profilDto) {
        return profilService.saveProfil(profilDto);
    }

    // Appelé par PilotageService pour enrichir les alertes avec le pseudo du joueur, ainsi que
    // par le frontend Angular pour afficher un profil. Un utilisateur ne peut lire que son propre
    // profil, sauf s'il a le rôle ADMIN ou MODERATOR.
    @GetMapping("/{id}")
    public ResponseEntity<ProfilDto> getById(@PathVariable Long id, Authentication authentication) {
        Optional<ProfilDto> profil = profilService.getProfil(id);
        if (profil.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        if (!isOwnerOrPrivileged(authentication, profil.get())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(profil.get());
    }

    // Réservé aux ADMIN (voir SecurityConfig) — permet de promouvoir/rétrograder un profil.
    @PatchMapping("/{id}/role")
    public ProfilDto updateRole(@PathVariable Long id, @Valid @RequestBody RoleUpdateDto roleUpdateDto) {
        return profilService.updateRole(id, roleUpdateDto.getRole());
    }

    private boolean isOwnerOrPrivileged(Authentication authentication, ProfilDto profil) {
        if (authentication == null || authentication.getName() == null) {
            return false;
        }
        if (authentication.getName().equals(profil.getName())) {
            return true;
        }
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if (authority.getAuthority().equals("ROLE_ADMIN") || authority.getAuthority().equals("ROLE_MODERATOR")) {
                return true;
            }
        }
        return false;
    }
}
