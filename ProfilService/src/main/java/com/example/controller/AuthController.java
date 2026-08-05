package com.example.controller;

import java.util.Map;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.dto.LoginRequestDto;
import com.example.entity.Profil;
import com.example.securite.JwtTokenProvider;
import com.example.service.ProfilService;

import jakarta.validation.Valid;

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
    public ResponseEntity<Map<String, String>> login(@Valid @RequestBody LoginRequestDto loginRequest) {
        Optional<Profil> profilOpt = profilService.authenticate(loginRequest.getUsername(), loginRequest.getPassword());
        if (profilOpt.isEmpty()) {
            return ResponseEntity.status(401).body(Map.of("error", "Identifiants invalides"));
        }
        Profil profil = profilOpt.get();
        String token = jwtTokenProvider.generateToken(profil.getName(), profil.getRole());
        return ResponseEntity.ok(Map.of("token", token, "role", profil.getRole()));
    }
}
