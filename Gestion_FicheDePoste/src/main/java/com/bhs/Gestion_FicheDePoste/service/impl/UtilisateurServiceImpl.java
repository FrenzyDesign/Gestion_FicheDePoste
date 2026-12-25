package com.bhs.Gestion_FicheDePoste.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.bhs.Gestion_FicheDePoste.dto.UtilisateurDTO;
import com.bhs.Gestion_FicheDePoste.entity.Role;
import com.bhs.Gestion_FicheDePoste.entity.Utilisateur;
import com.bhs.Gestion_FicheDePoste.exception.BusinessRuleException;
import com.bhs.Gestion_FicheDePoste.exception.ForbiddenOperationException;
import com.bhs.Gestion_FicheDePoste.exception.ResourceNotFoundException;
import com.bhs.Gestion_FicheDePoste.repository.RoleRepository;
import com.bhs.Gestion_FicheDePoste.repository.UtilisateurRepository;
import com.bhs.Gestion_FicheDePoste.service.UtilisateurService;

@Service
public class UtilisateurServiceImpl implements UtilisateurService {
    
    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private RoleRepository roleRepository;
    
    @Autowired
    private PasswordEncoder passwordEncoder;

    //Authentification
    @Override
    public Optional<Utilisateur> authenticate(String email, String password){
        //Récuperer l'utilisateur par email
        Utilisateur user = utilisateurRepository.findByEmail(email)
            .orElseThrow(() -> new BadCredentialsException("Email ou mot de passe incorrect"));
        //Vérifier la correspondance des mots de passe
        if(!passwordEncoder.matches(password, user.getPassword())){
            throw new BadCredentialsException("Email ou mot de passe incorrect");
        }
        //Retourner l'utilisateur authentifié
        return Optional.of(user);
    }
    //Utilisateur connecté
    @Override
    public Utilisateur getCurrentUser(){
        //Récupération de l'objet Authentification depuis le contexte Spring Security
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        //L'email est stocké dans Authentification
        String email = auth.getName(); //email utilisé pour l'authentification

        //Retourne l'utilisateur complet depuis la base de donnée
        return utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
    }

    //Vérification métier des rôles
    @Override
    public boolean hasAuthority(String authority){
        
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        return auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals(authority));
    }

    //Vérification des rôles
    @Override
    public boolean hasRole(Utilisateur user, String roleName){
        //Parcourt tous les rôles des utilisateurs et vérifie si l'un correspond
        return user.getRoles().stream().anyMatch(role -> role.getRole_name().equals(roleName));
    }

    //Vérification des permissions
    @Override
    public boolean hasPermission(Utilisateur user, String permission){
        //Récupération de toutes les permissions de l'utilisateur et vérifie sa présence
        return getUserPermissions(user).contains(permission);
    }

    //Permissions calculées à partir des rôles
    @Override
    public List<String> getUserPermissions(Utilisateur user){
        //Utilisation d'un Set pour éviter les doublons
        Set<String> permissions = new HashSet<>();
        
        //Pour chaque rôle, on ajoute ses permissions spécifiques
        user.getRoles().forEach(role -> {
            switch (role.getRole_name()) {
                case "ADMIN":
                    permissions.add("MANAGE_USERS"); //Création et Suppression des users
                    permissions.add("ASSIGN_ROLE"); //Distribution des rôles
                    break;
                case "RH":
                    permissions.add("VIEW_FICHE"); //Voir fiche
                    permissions.add("SEARCH_FICHE"); //Recherche
                    permissions.add("CREATE_FICHE"); //Créer fiche
                    permissions.add("EDIT_FICHE"); //Modifier fiche
                    permissions.add("ARCHIVE_FICHE"); //Modifier fiche
                    permissions.add("EXPORT_PDF"); //Exporter PDF
                    permissions.add("EXPORT_EXCEL"); //Exporter Excel
                    permissions.add("VIEW_VERSIONS"); //Consulter les versions d'une fiche
                    break;
                case "MANAGER":
                    permissions.add("VIEW_FICHE"); //Voir fiche
                    permissions.add("SEARCH_FICHE"); //Recherche
                    permissions.add("VALIDATE_FICHE"); //Valider fiche
                    permissions.add("REJECT_FICHE"); //Refuser une fiche en brouillon (avec motif)
                    permissions.add("VIEW_VERSIONS"); //Consulter les versions d'une fiche
                    permissions.add("EXPORT_PDF"); //Exporter PDF
                    break;
                case "DCH":
                    permissions.add("VIEW_FICHE"); //Voir fiche
                    permissions.add("SEARCH_FICHE"); //Recherche
                    permissions.add("APPROVE_FICHE"); //Approuver fiche
                    permissions.add("REJECT_FICHE"); //Refuser une fiche en validation (avec motif)
                    permissions.add("VIEW_VERSIONS"); //Consulter les versions d'une fiche
                    permissions.add("EXPORT_PDF"); //Exporter PDF    
                    break;
                case "AGENT":
                    permissions.add("VIEW_FICHE"); //Voir fiche
                    permissions.add("READ_ONLY"); //Lecture seule
                    permissions.add("SEARCH_FICHE"); //Recherche
                    break;
                case "AUDIT":
                    permissions.add("VIEW_FICHE"); //Voir fiche
                    permissions.add("READ_ONLY"); //Lecture seule
                    permissions.add("VIEW_HISTORY"); //Voir audit 
                    permissions.add("VIEW_VERSIONS"); //Consulter les versions d'une fiche
                    permissions.add("SEARCH_FICHE"); //Recherche
                    break;
            }
        });
        //Conversion en List pour être compatible au reste du code
        return new ArrayList<>(permissions);
    }

    //Matrice de droits pour le frontend (Angular)
    @Override
    public Map<String, Boolean> getAccessMatrix(Utilisateur user){
        //Récupérer toutes les permissions
        List<String> perms = getUserPermissions(user);
        
        //Créer la Map qui sera envoyé au frontend
        Map<String, Boolean> access = new HashMap<>();

        //Chaque clé correspond à un bouton du menu sur Angular
            access.put("CAN_CREATE_FICHE", perms.contains("CREATE_FICHE"));
            access.put("CAN_EDIT_FICHE", perms.contains("EDIT_FICHE"));
            access.put("CAN_ARCHIVE_FICHE", perms.contains("ARCHIVE_FICHE"));
            access.put("CAN_VALIDATE_FICHE",perms.contains("VALIDATE_FICHE"));
            access.put("CAN_APPROVE_FICHE", perms.contains("APPROVE_FICHE"));
            access.put("CAN_REJECT_FICHE", perms.contains("REJECT_FICHE"));
            access.put("CAN_VIEW_VERSIONS", perms.contains("VIEW_VERSIONS"));
            access.put("CAN_VIEW_HISTORY",perms.contains("VIEW_HISTORY"));
            access.put("CAN_VIEW_FICHE",perms.contains("VIEW_FICHE"));
            access.put("CAN_READ_ONLY",perms.contains("READ_ONLY"));
            access.put("CAN_SEARCH_FICHE", perms.contains("SEARCH_FICHE"));
            access.put("CAN_EXPORT_PDF", perms.contains("EXPORT_PDF"));
            access.put("CAN_EXPORT_EXCEL", perms.contains("EXPORT_EXCEL"));
            access.put("CAN_MANAGE_USERS", perms.contains("MANAGE_USERS"));
            access.put("CAN_ASSIGN_ROLE", perms.contains("ASSIGN_ROLE"));
            
        return access;
    }

    //Vérifications
    @Override
    public boolean existsByEmail(String email){
        return utilisateurRepository.existsByEmail(email);
    }
    @Override
    public Utilisateur findById(Integer userId){
        return utilisateurRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));

    }

    //Gestion des utilisateurs
    //Création des utilisateurs
    @Override
    public Utilisateur createUser(String username, String email, String password){
        //L'email doit être unique
        if (utilisateurRepository.existsByEmail(email.trim())) {
            throw new BusinessRuleException("Un utilisateur avec cet email existe déjà.");
        }
        Utilisateur created = new Utilisateur();
        created.setEmail(email.trim());
        created.setUsername(username.trim());
        //Hash du mot de passe avant sauvegarde
        created.setPassword(passwordEncoder.encode(password));
        created.setCreated_at(LocalDateTime.now());
        return utilisateurRepository.save(created);
    }
    //Modification des utilisateurs
    @Override
    public Utilisateur updateUser(Integer id, String username, String email){
        //Recherche de l'utilisateur
        Utilisateur user = utilisateurRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
        //L'email ne doit pas appartenir à un autre utilisateur
        utilisateurRepository.findByEmail(email.trim())
            .filter(autre -> !autre.getUser_id().equals(id))
            .ifPresent(autre -> {
                throw new BusinessRuleException("Cet email est déjà utilisé par un autre utilisateur.");
            });
        user.setEmail(email.trim());
        user.setUsername(username.trim());
        user.setUpdated_at(LocalDateTime.now());
        return utilisateurRepository.save(user);
    }
    //Changement du mot de passe des utilisateurs
    @Override
    public void changePassword(Integer id, String newPassword){
        //Recherche de l'utilisateur
        Utilisateur user = utilisateurRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setUpdated_at(LocalDateTime.now());
        utilisateurRepository.save(user);
    }
    //Suppression de l'utilisateur
    @Override
    public void deleteUser(Integer id){
        //Vérification du droit de l'administrateur
        Utilisateur admin = getCurrentUser();
        if (!hasPermission(admin, "MANAGE_USERS")) {
            throw new ForbiddenOperationException("Vous n'avez pas le droit de supprimer un utilisateur");
        }
        //Vérifier l'identifiant
        if (!utilisateurRepository.existsById(id)) {
            throw new ResourceNotFoundException("Utilisateur introuvable");
        }
        //Un administrateur ne peut pas supprimer son propre compte
        if (admin.getUser_id() != null && admin.getUser_id().equals(id)) {
            throw new BusinessRuleException("Vous ne pouvez pas supprimer votre propre compte.");
        }
        //Supprimer l'utilisateur
        utilisateurRepository.deleteById(id);
    }
    //Attribution du rôle
    @Override
    public void assignRoleToUser(String email, Integer roleId){
        //Vérification de l'utilisateur
        Utilisateur user = utilisateurRepository.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
            //Vérification du rôle
        Role r = roleRepository.findById(roleId)
            .orElseThrow(() -> new ResourceNotFoundException("Rôle introuvable"));
        //Ajout et Enregistrement
        user.getRoles().add(r);
        user.setUpdated_at(LocalDateTime.now());
        utilisateurRepository.save(user);
    }
    //Retrait du rôle
    @Override
    public void removeRoleFromUser(Integer userId, Integer roleId){
        //Vérification de l'utilisateur
        Utilisateur user = utilisateurRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
            //Vérification du rôle
        Role r = roleRepository.findById(roleId)
            .orElseThrow(() -> new ResourceNotFoundException("Rôle introuvable"));
        //Retrait et Enregistrement
        user.getRoles().remove(r);
        user.setUpdated_at(LocalDateTime.now());
        utilisateurRepository.save(user);
    }
    public UtilisateurDTO ToDto(Utilisateur user) {
        UtilisateurDTO dto = new UtilisateurDTO();
        dto.setId(user.getUser_id());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setRoles(   
          user.getRoles()
            .stream()
            .map(Role::getRole_name)
            .toList()  
        );
        return dto;
    }   
    @Override
    public List<UtilisateurDTO> getAllUsersList() {
        return utilisateurRepository.findAll()
            .stream()
            .map(this::ToDto)
            .toList();
    }
}
