package com.example.service;

import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.dao.ProfilRepository;
import com.example.dto.ProfilDto;
import com.example.entity.Profil;

@Service
public class ProfilService {

    private static final String DEFAULT_ROLE = "PLAYER";

    // Hash BCrypt factice (sans correspondance possible) utilisé pour uniformiser le temps de
    // réponse du login quand le profil n'existe pas — évite une timing attack révélant
    // l'existence d'un nom d'utilisateur via le court-circuit du "||".
    private static final String DUMMY_HASH = "$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5vT9J5cYK6NqZzq7EK2h/L7EEDDTG";

    private final ProfilRepository profilRepository;
    private final PasswordEncoder passwordEncoder;

    public ProfilService(ProfilRepository profilRepository, PasswordEncoder passwordEncoder) {
        this.profilRepository = profilRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public ProfilDto saveProfil(ProfilDto profilDto) {
        if (profilRepository.findByName(profilDto.getName()).isPresent()) {
            throw new IllegalArgumentException("Ce nom est déjà pris");
        }

        Profil profil = new Profil();
        profil.setName(profilDto.getName());
        profil.setPasswordHash(passwordEncoder.encode(profilDto.getPassword()));
        // Création publique : le rôle envoyé par le client n'est JAMAIS pris en compte, pour
        // éviter un mass assignment permettant de s'auto-attribuer ADMIN/MODERATOR.
        profil.setRole(DEFAULT_ROLE);

        Profil saved = profilRepository.save(profil);
        return toDto(saved);
    }

    /**
     * Change le rôle d'un profil existant. Endpoint appelant réservé aux ADMIN (voir SecurityConfig).
     */
    @Transactional
    public ProfilDto updateRole(Long id, String newRole) {
        if (newRole == null || newRole.isBlank()) {
            throw new IllegalArgumentException("Role requis");
        }
        Profil profil = profilRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Profil introuvable"));
        profil.setRole(newRole);
        Profil saved = profilRepository.save(profil);
        return toDto(saved);
    }

    public Optional<ProfilDto> getProfil(Long id) {
        return profilRepository.findById(id).map(this::toDto);
    }

    /**
     * Vérifie les identifiants et renvoie le profil si valides, Optional vide sinon.
     * passwordEncoder.matches() est TOUJOURS exécuté (même contre un hash factice si le profil
     * n'existe pas) afin que le temps de réponse ne dépende pas de l'existence du compte.
     */
    public Optional<Profil> authenticate(String name, String rawPassword) {
        Optional<Profil> profilOpt = profilRepository.findByName(name);
        String hashToCheck = profilOpt.map(Profil::getPasswordHash).orElse(DUMMY_HASH);
        boolean matches = passwordEncoder.matches(rawPassword, hashToCheck);
        return (profilOpt.isPresent() && matches) ? profilOpt : Optional.empty();
    }

    private ProfilDto toDto(Profil profil) {
        ProfilDto dto = new ProfilDto();
        dto.setId(profil.getId());
        dto.setName(profil.getName());
        dto.setRole(profil.getRole());
        // password volontairement jamais renvoyé
        return dto;
    }
}
