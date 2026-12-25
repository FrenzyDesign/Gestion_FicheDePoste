package com.bhs.Gestion_FicheDePoste.service;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.bhs.Gestion_FicheDePoste.dto.FichePosteRequest;
import com.bhs.Gestion_FicheDePoste.dto.FichePosteSearchCriteria;
import com.bhs.Gestion_FicheDePoste.entity.Audit;
import com.bhs.Gestion_FicheDePoste.entity.FichePoste;
import com.bhs.Gestion_FicheDePoste.entity.Utilisateur;

public interface FichePosteService {
    FichePoste create (FichePosteRequest request, Utilisateur user);
    FichePoste update (Integer ficheId, FichePosteRequest request, Utilisateur user);
    /** Modification avec contrôle de la version lue par l'utilisateur (modifications simultanées). */
    FichePoste update (Integer ficheId, FichePosteRequest request, Utilisateur user, Integer versionAttendue);
    FichePoste soumettreFiche (Integer ficheId, Utilisateur user);
    FichePoste validatedFiche (Integer ficheId, Utilisateur user);
    FichePoste approvedFiche (Integer ficheId, Utilisateur user);
    FichePoste refuserFiche (Integer ficheId, String motif, Utilisateur user);
    FichePoste archiverFiche (Integer ficheId, Utilisateur user);
    void deleteFiche (Integer ficheId, Utilisateur user);
    List<FichePoste> searchFiche (FichePosteSearchCriteria critere, Utilisateur user);
    Page<FichePoste> searchFichePage (FichePosteSearchCriteria critere, Pageable pageable, Utilisateur user);
    FichePoste consulterFiche(Integer id, Utilisateur user);
    List<Audit> consulterHistorique(Integer ficheId, Utilisateur user);
    FichePoste getFicheById(Integer ficheid, Utilisateur user);
    List<FichePoste> getAllFiches(Utilisateur user);
}