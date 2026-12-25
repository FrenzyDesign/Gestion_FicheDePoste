package com.bhs.Gestion_FicheDePoste.dto;

import java.time.LocalDateTime;

public record FichePosteVersionDTO(
        Integer version_id, Integer fiche_id, Integer numero_version, String intitule_poste, String direction,
        String departement, String service, String rattachement_hierarchique, String mission_principale,
        String activites_detaillees, String responsabilites, String competences_techniques,
        String competences_comportementales, String niveau_etudes, String experience_minimale,
        String certifications, String kpis, String risques, String auteurNom, LocalDateTime date_version,
        String motif_modification, String statut_avant) {
}