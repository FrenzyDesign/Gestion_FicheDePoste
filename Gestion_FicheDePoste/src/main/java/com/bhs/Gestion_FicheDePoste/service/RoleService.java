package com.bhs.Gestion_FicheDePoste.service;

import java.util.List;
import java.util.Optional;

import com.bhs.Gestion_FicheDePoste.entity.Role;

public interface RoleService {
    List<Role> getAllRoles();
    Optional<Role> getRoleById(Integer id);
    Role createRole(Role role);
    void deleteRole(Integer id);
}
