package com.example.securite;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;

@Component
public class JwtTokenProvider {

    @Value("${jwt.secret}")
    private String secret;

    private Key signingKey;

    private static final long VALIDITY = 1000 * 60 * 60; // 1 heure

    /**
     * ✅ Clé JWT HS256 sécurisée (>= 256 bits), calculée une seule fois au démarrage
     * plutôt qu'à chaque appel.
     */
    @PostConstruct
    private void init() {
        byte[] keyBytes = Decoders.BASE64.decode(secret);
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * ✅ Génération du token — le rôle est embarqué comme claim pour que chaque
     * service puisse vérifier les autorisations sans rappeler ProfilService.
     */
    public String generateToken(String username, String role) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + VALIDITY);

        return Jwts.builder()
                .setSubject(username)
                .claim("role", role)
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .signWith(signingKey, SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * Parsing unique des claims, réutilisé par validateToken/getUsername/getRole (DRY).
     */
    private Claims parseClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(signingKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * ✅ Validation du token
     */
    public boolean validateToken(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    /**
     * ✅ Extraction du username
     */
    public String getUsername(String token) {
        return parseClaims(token).getSubject();
    }

    /**
     * ✅ Extraction du rôle
     */
    public String getRole(String token) {
        return parseClaims(token).get("role", String.class);
    }
}
