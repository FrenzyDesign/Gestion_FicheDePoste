package com.bhs.Gestion_FicheDePoste.dto;
import java.time.LocalDateTime;
public record FichePosteDTO(
        Integer fiche_id, String intitule_poste, String direction, String departement, String service,
        String rattachement_hierarchique, String mission_principale, String activites_detaillees,
        String responsabilites, String competences_techniques, String competences_comportementales,
        String niveau_etudes, String experience_minimale, String certifications, String kpis, String risques,
        String statut, Integer version, String motif_refus, LocalDateTime created_at, LocalDateTime updated_at,
        String createurNom, String validateurNom, String approbateurNom,
        Integer createurId, Integer validateurId) { }