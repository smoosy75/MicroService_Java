package com.example.dto;

import jakarta.validation.constraints.NotBlank;

public class BanRequestDto {

    @NotBlank
    private String playerId;

    @NotBlank
    private String reason;

    @NotBlank
    private String adminUsername;

    public BanRequestDto() {
    }

    public String getPlayerId() {
        return playerId;
    }

    public void setPlayerId(String playerId) {
        this.playerId = playerId;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getAdminUsername() {
        return adminUsername;
    }

    public void setAdminUsername(String adminUsername) {
        this.adminUsername = adminUsername;
    }
}
