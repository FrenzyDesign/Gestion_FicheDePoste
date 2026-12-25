package com.bhs.Gestion_FicheDePoste.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RefusRequest(
        @NotBlank(message = "Le motif du refus est obligatoire") @Size(max = 255, message = "255 caractères maximum") String motif) {
}