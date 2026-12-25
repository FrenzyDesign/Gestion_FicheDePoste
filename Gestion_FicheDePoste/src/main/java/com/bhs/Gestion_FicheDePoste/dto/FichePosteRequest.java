package com.bhs.Gestion_FicheDePoste.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FichePosteRequest(
        @NotBlank(message = "L'intitulé du poste est obligatoire") @Size(max = 50, message = "50 caractères maximum") String intitule_poste,
        @Size(max = 50, message = "50 caractères maximum") String direction,
        @Size(max = 50, message = "50 caractères maximum") String departement,
        @Size(max = 50, message = "50 caractères maximum") String service,
        @Size(max = 40, message = "40 caractères maximum") String rattachement_hierarchique,
        @Size(max = 500, message = "500 caractères maximum") String mission_principale,
        @Size(max = 1000, message = "1000 caractères maximum") String activites_detaillees,
        @Size(max = 1000, message = "1000 caractères maximum") String responsabilites,
        @Size(max = 1000, message = "1000 caractères maximum") String competences_techniques,
        @Size(max = 1000, message = "1000 caractères maximum") String competences_comportementales,
        @Size(max = 50, message = "50 caractères maximum") String niveau_etudes,
        @Size(max = 50, message = "50 caractères maximum") String experience_minimale,
        @Size(max = 255, message = "255 caractères maximum") String certifications,
        @Size(max = 255, message = "255 caractères maximum") String kpis,
        @Size(max = 255, message = "255 caractères maximum") String risques,
        @Size(max = 255, message = "255 caractères maximum") String motif_modification) {
}