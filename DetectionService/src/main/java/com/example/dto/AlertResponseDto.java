package com.example.dto;

import com.example.entity.Alert;
import com.example.entity.AlertLevel;

import java.time.LocalDateTime;

/**
 * DTO exposé par l'API — évite de retourner directement l'entité JPA Alert.
 */
public class AlertResponseDto {

    private Long id;
    private AlertLevel level;
    private String message;
    private String relatedPlayerId;
    private LocalDateTime detectedAt;

    public AlertResponseDto() {}

    public static AlertResponseDto fromEntity(Alert alert) {
        AlertResponseDto dto = new AlertResponseDto();
        dto.id = alert.getId();
        dto.level = alert.getLevel();
        dto.message = alert.getMessage();
        dto.relatedPlayerId = alert.getRelatedPlayerId();
        dto.detectedAt = alert.getDetectedAt();
        return dto;
    }

    public Long getId() { return id; }
    public AlertLevel getLevel() { return level; }
    public String getMessage() { return message; }
    public String getRelatedPlayerId() { return relatedPlayerId; }
    public LocalDateTime getDetectedAt() { return detectedAt; }
}
