package com.bhs.Gestion_FicheDePoste.service;

import com.bhs.Gestion_FicheDePoste.dto.FichePosteSearchCriteria;
import java.util.List;

import com.bhs.Gestion_FicheDePoste.entity.Utilisateur;

public interface FichePosteExportService {
    //Exportation PDF (Fiche selectionnée)
    byte[] exportSelectedFichesToPdf(List<Integer> ficheIds, Utilisateur user);
    //Exportation PDF (Toutes les fiches)
    byte[] exportAllFichesToPdf(Utilisateur user);
    //Exportation Excel
    byte[] exportExcel(Utilisateur user);
    /** Export Excel des seules fiches qui répondent aux critères de recherche (statut, direction…). */
    byte[] exportExcel(Utilisateur user, FichePosteSearchCriteria critere);
}
