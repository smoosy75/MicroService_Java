package com.example.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.entity.Profil;
import com.example.securite.JwtTokenProvider;
import com.example.service.ProfilService;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final JwtTokenProvider jwtTokenProvider;
    private final ProfilService profilService;

    public AuthController(JwtTokenProvider jwtTokenProvider, ProfilService profilService) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.profilService = profilService;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestParam String username, @RequestParam String password) {
        Profil profil = profilService.authenticate(username, password);
        if (profil == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Identifiants invalides"));
        }
        String token = jwtTokenProvider.generateToken(profil.getName(), profil.getRole());
        return ResponseEntity.ok(Map.of("token", token, "role", profil.getRole()));
    }
}
