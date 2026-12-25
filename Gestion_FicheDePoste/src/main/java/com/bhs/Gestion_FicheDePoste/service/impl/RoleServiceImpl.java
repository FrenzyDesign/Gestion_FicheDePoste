package com.bhs.Gestion_FicheDePoste.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.bhs.Gestion_FicheDePoste.entity.Role;
import com.bhs.Gestion_FicheDePoste.repository.RoleRepository;
import com.bhs.Gestion_FicheDePoste.service.RoleService;

@Service
public class RoleServiceImpl implements RoleService{
    @Autowired
    private RoleRepository roleRepository;

    //Récupérer tous les rôles
    @Override
    public List<Role> getAllRoles(){
        return roleRepository.findAll();
    }

    //Récupérer un rôle par ID
    @Override
    public Optional<Role> getRoleById(Integer id){
        return roleRepository.findById(id);
    }
    
    //Créer un rôle (Administrateur uniquement)
    @Override
    public Role createRole(Role role){
        return roleRepository.save(role);
    }

    //Supprimer un rôle (Administrateur uniquement)
    @Override
    public void deleteRole(Integer id)
    {
        roleRepository.deleteById(id);
    }
}
