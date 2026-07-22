package com.example.dto;

import java.time.LocalDateTime;

/**
 * Représente une alerte telle que renvoyée par GET /internal/alerts sur DetectionService.
 * PilotageService n'a pas sa propre copie des alertes (chaque service garde ses données) —
 * ce DTO découple la lecture cross-service du modèle interne de DetectionService.
 */
public class RemoteAlertDto {

    private String level;
    private String message;
    private LocalDateTime detectedAt;
    private String relatedPlayerId;

    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public LocalDateTime getDetectedAt() { return detectedAt; }
    public void setDetectedAt(LocalDateTime detectedAt) { this.detectedAt = detectedAt; }
    public String getRelatedPlayerId() { return relatedPlayerId; }
    public void setRelatedPlayerId(String relatedPlayerId) { this.relatedPlayerId = relatedPlayerId; }
}
