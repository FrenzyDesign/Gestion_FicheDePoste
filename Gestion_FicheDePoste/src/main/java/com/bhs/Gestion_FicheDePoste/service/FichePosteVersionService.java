package com.bhs.Gestion_FicheDePoste.service;

import java.util.List;
import com.bhs.Gestion_FicheDePoste.dto.VersionComparisonDTO;
import com.bhs.Gestion_FicheDePoste.dto.VersionHistoriqueDTO;
import com.bhs.Gestion_FicheDePoste.entity.FichePoste;
import com.bhs.Gestion_FicheDePoste.entity.FichePosteVersion;
import com.bhs.Gestion_FicheDePoste.entity.StatutFiche;
import com.bhs.Gestion_FicheDePoste.entity.Utilisateur;

public interface FichePosteVersionService {
    FichePosteVersion enregistrerVersion(FichePoste fiche, Utilisateur auteur, String motif, StatutFiche statutAvant);
    List<VersionHistoriqueDTO> listerVersions(Integer ficheId);
    VersionHistoriqueDTO getVersion(Integer ficheId, Integer numero);
    VersionComparisonDTO comparer(Integer ficheId, Integer versionAvant, Integer versionApres);
}