package com.bhs.Gestion_FicheDePoste.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.bhs.Gestion_FicheDePoste.dto.UtilisateurDTO;
import com.bhs.Gestion_FicheDePoste.entity.Utilisateur;

public interface UtilisateurService {
    //Authentification
    Optional<Utilisateur> authenticate(String email, String password);

    //Utilisateur connecté
    Utilisateur getCurrentUser();

    //Vérification des rôles
    boolean hasRole(Utilisateur user, String roleName);

    //Vérification des permissions
    boolean hasPermission(Utilisateur user, String permission);

    //Vérification métier des rôles
    boolean hasAuthority(String authority);
    
    //Permissions calculées à partir des rôles
    List<String> getUserPermissions(Utilisateur user);

    //Matrice de droits pour le frontend (Angular)
    Map<String, Boolean> getAccessMatrix(Utilisateur user);

    //Vérifications
    boolean existsByEmail(String email);
    Utilisateur findById(Integer userId);

    //Gestion des utilisateurs
    Utilisateur createUser(String username, String email, String password);
    Utilisateur updateUser(Integer id, String username, String email);
    void changePassword(Integer id, String password);
    void deleteUser(Integer id);
    Utilisateur desactiverUtilisateur(Integer id);
    Utilisateur reactiverUtilisateur(Integer id);
    void assignRoleToUser(String email, Integer roleId);
    void removeRoleFromUser(Integer userId, Integer roleId);
    List<UtilisateurDTO> getAllUsersList();
}
