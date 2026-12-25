package com.bhs.Gestion_FicheDePoste.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.bhs.Gestion_FicheDePoste.entity.FichePosteVersion;

public interface FichePosteVersionRepository extends Repository<FichePosteVersion, Integer> {

    FichePosteVersion save(FichePosteVersion version);

    @Query("select v from FichePosteVersion v where v.fiche.fiche_id = :ficheId order by v.numero_version desc")
    List<FichePosteVersion> findAllByFicheId(@Param("ficheId") Integer ficheId);

    @Query("select v from FichePosteVersion v where v.fiche.fiche_id = :ficheId and v.numero_version = :numero")
    Optional<FichePosteVersion> findByFicheIdAndNumero(@Param("ficheId") Integer ficheId,
                                                       @Param("numero") Integer numero);
}