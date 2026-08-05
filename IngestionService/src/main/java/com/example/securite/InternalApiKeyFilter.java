package com.example.securite;

import java.io.IOException;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Authentification machine-a-machine pour les endpoints internes qui ne portent pas
 * de JWT utilisateur (ex : /api/ingest reçoit des logs envoyés par des serveurs de
 * jeu, pas par des joueurs connectés via ProfilService).
 *
 * Vérifie la présence et la validité du header {@code X-Internal-Api-Key} sur les
 * routes protégées (/api/ingest et les endpoints Actuator sensibles, hors
 * /actuator/health). Convention partagée avec ProfilService/DetectionService pour
 * leurs routes /internal/**.
 */
@Component
public class InternalApiKeyFilter extends OncePerRequestFilter {

    public static final String HEADER_NAME = "X-Internal-Api-Key";

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    private static final List<String> PROTECTED_PATTERNS = List.of(
            "/api/ingest",
            "/api/ingest/**",
            "/actuator/**"
    );

    private static final List<String> EXCLUDED_PATTERNS = List.of(
            "/actuator/health",
            "/actuator/health/**"
    );

    @Value("${internal.api.key}")
    private String expectedApiKey;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        if (!isProtected(request.getRequestURI())) {
            filterChain.doFilter(request, response);
            return;
        }

        String providedKey = request.getHeader(HEADER_NAME);

        if (providedKey == null || providedKey.isBlank()) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Header " + HEADER_NAME + " manquant");
            return;
        }

        if (!expectedApiKey.equals(providedKey)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Cle API interne invalide");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean isProtected(String path) {
        boolean matchesProtected = PROTECTED_PATTERNS.stream().anyMatch(pattern -> PATH_MATCHER.match(pattern, path));
        boolean matchesExcluded = EXCLUDED_PATTERNS.stream().anyMatch(pattern -> PATH_MATCHER.match(pattern, path));
        return matchesProtected && !matchesExcluded;
    }
}
