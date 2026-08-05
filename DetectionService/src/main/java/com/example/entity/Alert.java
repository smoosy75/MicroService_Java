package com.example.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name = "alerts")
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertLevel level; // WARNING (Suspect) ou CRITICAL (Triche avérée)

    @Column(nullable = false)
    private String message; // "Tir impossible : Distance > Portée max"

    private String relatedPlayerId; // Le tricheur
    private LocalDateTime detectedAt;

    @PrePersist
    protected void onCreate() {
        this.detectedAt = LocalDateTime.now();
    }

    // Getters et Setters...
    public Long getId() { return id; }
    public AlertLevel getLevel() { return level; }
    public void setLevel(AlertLevel level) { this.level = level; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getRelatedPlayerId() { return relatedPlayerId; }
    public void setRelatedPlayerId(String id) { this.relatedPlayerId = id; }
    public LocalDateTime getDetectedAt() { return detectedAt; }
}