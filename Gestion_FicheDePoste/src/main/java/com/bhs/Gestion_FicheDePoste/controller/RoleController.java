package com.bhs.Gestion_FicheDePoste.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bhs.Gestion_FicheDePoste.repository.RoleRepository;

/** Liste des rôles (id + nom) pour l'administration : le frontend n'a plus besoin de coder les identifiants en dur. */
@RestController
@RequestMapping("/api/roles")
public class RoleController {

    public record RoleDTO(Integer id, String name, String description) {}

    private final RoleRepository roleRepository;

    public RoleController(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('MANAGE_USERS')")
    public ResponseEntity<List<RoleDTO>> lister() {
        return ResponseEntity.ok(roleRepository.findAll().stream()
                .map(r -> new RoleDTO(r.getRole_id(), r.getRole_name(), r.getDescription()))
                .toList());
    }
}
