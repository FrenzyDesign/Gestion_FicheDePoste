package com.bhs.Gestion_FicheDePoste.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import com.bhs.Gestion_FicheDePoste.dto.FichePosteDTO;
import com.bhs.Gestion_FicheDePoste.dto.FichePosteVersionDTO;
import com.bhs.Gestion_FicheDePoste.entity.FichePoste;
import com.bhs.Gestion_FicheDePoste.entity.FichePosteVersion;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface FichePosteMapper {

    @Mapping(target = "createurNom", source = "createur.username")
    @Mapping(target = "validateurNom", source = "validateur.username")
    @Mapping(target = "approbateurNom", source = "approbateur.username")
    @Mapping(target = "createurId", source = "createur.user_id")
    @Mapping(target = "validateurId", source = "validateur.user_id")
    FichePosteDTO toDto(FichePoste fiche);

    List<FichePosteDTO> toDtoList(List<FichePoste> fiches);

    @Mapping(target = "fiche_id", source = "fiche.fiche_id")
    @Mapping(target = "auteurNom", source = "auteur.username")
    FichePosteVersionDTO toDto(FichePosteVersion version);
}