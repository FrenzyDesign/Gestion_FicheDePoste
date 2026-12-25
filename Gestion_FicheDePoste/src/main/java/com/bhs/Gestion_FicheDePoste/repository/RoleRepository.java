package com.bhs.Gestion_FicheDePoste.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.bhs.Gestion_FicheDePoste.entity.Role;

@Repository
public interface RoleRepository extends JpaRepository<Role, Integer>{
    //Rechercher un rôle
    Optional<Role> findByRoleNameIgnoreCase (String roleName);
    //Vérifier si le rôle existe
    boolean existsByRoleName (String roleName);
}
