package com.example.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.dao.ProfilDao;
import com.example.dto.ProfilDto;
import com.example.entity.Profil;

@Service
public class ProfilService {

    private final ProfilDao profilDao;
    private final PasswordEncoder passwordEncoder;

    public ProfilService(ProfilDao profilDao, PasswordEncoder passwordEncoder) {
        this.profilDao = profilDao;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public ProfilDto saveProfil(ProfilDto profilDto) {
        if (profilDto.getPassword() == null || profilDto.getPassword().isBlank()) {
            throw new IllegalArgumentException("Password requis");
        }
        if (profilDao.findByName(profilDto.getName()) != null) {
            throw new IllegalArgumentException("Ce nom est déjà pris");
        }

        Profil profil = new Profil();
        profil.setName(profilDto.getName());
        profil.setPasswordHash(passwordEncoder.encode(profilDto.getPassword()));
        profil.setRole(profilDto.getRole() != null ? profilDto.getRole() : "PLAYER");

        Profil saved = profilDao.save(profil);
        return toDto(saved);
    }

    public ProfilDto getProfil(Long id) {
        Profil profil = profilDao.findById(id);
        return profil != null ? toDto(profil) : null;
    }

    /**
     * Vérifie les identifiants et renvoie le profil si valides, null sinon.
     */
    public Profil authenticate(String name, String rawPassword) {
        Profil profil = profilDao.findByName(name);
        if (profil == null || !passwordEncoder.matches(rawPassword, profil.getPasswordHash())) {
            return null;
        }
        return profil;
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
