package com.bhs.Gestion_FicheDePoste.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.bhs.Gestion_FicheDePoste.entity.Utilisateur;

@Repository
public interface UtilisateurRepository extends JpaRepository<Utilisateur, Integer>{
    //Recherche par utilisateur
    Optional <Utilisateur> findByEmail(String email);

    //Vérifier si un email existe déjà
    boolean existsByEmail(String email);

    //Recherche par nom complet (username)
    List <Utilisateur> findByUsernameContaining(String keyword);
}
