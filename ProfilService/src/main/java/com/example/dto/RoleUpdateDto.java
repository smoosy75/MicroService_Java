package com.example.dto;

import jakarta.validation.constraints.NotBlank;

public class RoleUpdateDto {

    @NotBlank
    private String role;

    public RoleUpdateDto() {
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
