package com.bhs.Gestion_FicheDePoste.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import com.bhs.Gestion_FicheDePoste.entity.FichePoste;

@Repository
public interface FichePosteRepository extends JpaRepository<FichePoste, Integer>,
        JpaSpecificationExecutor<FichePoste> {
}