package com.bhs.Gestion_FicheDePoste.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ChangePasswordRequest {
    @NotBlank(message = "Le nouveau mot de passe est obligatoire")
    @Size(min = 6, max = 72, message = "Entre 6 et 72 caractères")
    private String newPassword;

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    } 
}
