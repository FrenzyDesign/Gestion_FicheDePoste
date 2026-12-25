package com.bhs.Gestion_FicheDePoste.dto;

import java.util.List;

public record VersionComparisonDTO(Integer ficheId, Integer versionAvant, Integer versionApres,
        int nbChampsModifies, List<ChampDiffDTO> champs) {
}
