package com.bhs.Gestion_FicheDePoste.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bhs.Gestion_FicheDePoste.dto.AuthResponse;
import com.bhs.Gestion_FicheDePoste.dto.ChangePasswordRequest;
import com.bhs.Gestion_FicheDePoste.dto.LoginRequest;
import com.bhs.Gestion_FicheDePoste.dto.RoleRequest;
import com.bhs.Gestion_FicheDePoste.dto.UpdateUserRequest;
import com.bhs.Gestion_FicheDePoste.dto.UtilisateurDTO;
import com.bhs.Gestion_FicheDePoste.dto.UtilisateurRequest;
import com.bhs.Gestion_FicheDePoste.entity.Role;
import com.bhs.Gestion_FicheDePoste.entity.Utilisateur;
import com.bhs.Gestion_FicheDePoste.security.JwtTokenUtil;
import com.bhs.Gestion_FicheDePoste.service.UtilisateurService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/utilisateurs")
public class UtilisateurController {

    @Autowired
    private UtilisateurService utilisateurService;

    @Autowired
    private JwtTokenUtil jwtTokenUtil;

    //Authentification
    @PostMapping("/authenticate")
    public ResponseEntity<AuthResponse> authenticate(@Valid @RequestBody LoginRequest request) {
        Utilisateur user = utilisateurService.authenticate(request.getEmail(), request.getPassword())
            .orElseThrow(() -> new BadCredentialsException("Email ou mot de passe incorrect"));
        String token = jwtTokenUtil.generateToken(user.getEmail());
        AuthResponse response = new AuthResponse(
            user.getUser_id(),
            user.getUsername(),
            user.getEmail(),
            user.getRoles().stream().map(Role::getRole_name).toList(),
            token);
        return ResponseEntity.ok(response);
    }

    //Utilisateur connecté (DTO : jamais le mot de passe ni les fiches)
    @GetMapping("/me")
    public ResponseEntity<UtilisateurDTO> getCurrentUser() {
        Utilisateur user = utilisateurService.getCurrentUser();
        return ResponseEntity.ok(UtilisateurDTO.from(user));
    }

    //Matrice d'accès pour le frontend
    @GetMapping("/access-matrix")
    public ResponseEntity<Map<String, Boolean>> getAccessMatrix() {
        Utilisateur user = utilisateurService.getCurrentUser();
        return ResponseEntity.ok(utilisateurService.getAccessMatrix(user));
    }

    //Créer un utilisateur (Administrateur)
    @PreAuthorize("hasAuthority('MANAGE_USERS')")
    @PostMapping
    public ResponseEntity<UtilisateurDTO> createUser(@Valid @RequestBody UtilisateurRequest request) {
        Utilisateur created = utilisateurService.createUser(request.getUsername(), request.getEmail(), request.getPassword());
        return ResponseEntity.status(HttpStatus.CREATED).body(UtilisateurDTO.from(created));
    }

    //Modifier un utilisateur (Administrateur)
    @PreAuthorize("hasAuthority('MANAGE_USERS')")
    @PutMapping("/{id}")
    public ResponseEntity<UtilisateurDTO> updateUser(@PathVariable Integer id, @Valid @RequestBody UpdateUserRequest request) {
        Utilisateur updated = utilisateurService.updateUser(id, request.getUsername(), request.getEmail());
        return ResponseEntity.ok(UtilisateurDTO.from(updated));
    }

    //Changer le mot de passe (Administrateur)
    @PreAuthorize("hasAuthority('MANAGE_USERS')")
    @PutMapping("/{id}/password")
    public ResponseEntity<Void> changePassword(@PathVariable Integer id, @Valid @RequestBody ChangePasswordRequest request) {
        utilisateurService.changePassword(id, request.getNewPassword());
        return ResponseEntity.noContent().build();
    }

    //Désactiver un utilisateur (Administrateur) : le compte n'est jamais supprimé
    @PreAuthorize("hasAuthority('MANAGE_USERS')")
    @PutMapping("/{id}/desactiver")
    public ResponseEntity<UtilisateurDTO> desactiverUser(@PathVariable Integer id) {
        return ResponseEntity.ok(UtilisateurDTO.from(utilisateurService.desactiverUtilisateur(id)));
    }

    //Réactiver un utilisateur (Administrateur)
    @PreAuthorize("hasAuthority('MANAGE_USERS')")
    @PutMapping("/{id}/reactiver")
    public ResponseEntity<UtilisateurDTO> reactiverUser(@PathVariable Integer id) {
        return ResponseEntity.ok(UtilisateurDTO.from(utilisateurService.reactiverUtilisateur(id)));
    }

    //Ancienne route de suppression : désactive le compte (compatibilité)
    @PreAuthorize("hasAuthority('MANAGE_USERS')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Integer id) {
        utilisateurService.desactiverUtilisateur(id);
        return ResponseEntity.noContent().build();
    }

    //Assigner un rôle à un utilisateur (Administrateur)
    @PreAuthorize("hasAuthority('ASSIGN_ROLE')")
    @PostMapping("/role")
    public ResponseEntity<?> assignRole(@Valid @RequestBody RoleRequest request) {
        Utilisateur admin = utilisateurService.getCurrentUser();
        if (!utilisateurService.hasPermission(admin, "ASSIGN_ROLE")) {
            return ResponseEntity.status(403).build();
        }
        utilisateurService.assignRoleToUser(request.getEmail(), request.getRoleId());
        return ResponseEntity.ok().build();
    }

    //Retirer un rôle
    @PreAuthorize("hasAuthority('ASSIGN_ROLE')")
    @DeleteMapping("/{id}/role/{roleId}")
    public ResponseEntity<Void> removeRole(@PathVariable Integer id, @PathVariable Integer roleId) {
        utilisateurService.removeRoleFromUser(id, roleId);
        return ResponseEntity.noContent().build();
    }

    //Lister tous les utilisateurs
    @PreAuthorize("hasAuthority('MANAGE_USERS')")
    @GetMapping
    public ResponseEntity<List<UtilisateurDTO>> getAllUsers() {
        return ResponseEntity.ok(utilisateurService.getAllUsersList());
    }
}