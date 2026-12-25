package com.bhs.Gestion_FicheDePoste.dto;
import  com.bhs.Gestion_FicheDePoste.entity.Utilisateur;
import com.bhs.Gestion_FicheDePoste.entity.Role;
import java.util.List;

public class UtilisateurDTO {
    private Integer id;
    private String username;
    private String email;
    private List<String> roles;
    private boolean actif = true;

    public static UtilisateurDTO from(Utilisateur u) {
        UtilisateurDTO dto = new UtilisateurDTO();
        dto.setId(u.getUser_id());
        dto.setUsername(u.getUsername());
        dto.setEmail(u.getEmail());
        dto.setActif(u.isActif());
        dto.setRoles(u.getRoles() == null ? List.of()
                : u.getRoles().stream().map(Role::getRole_name).toList());
        return dto;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public List<String> getRoles() {
        return roles;
    }

    public void setRoles(List<String> roles) {
        this.roles = roles;
    }


    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }
}
