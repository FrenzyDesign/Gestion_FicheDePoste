package com.bhs.Gestion_FicheDePoste.entity;

import java.util.List;

import jakarta.persistence.*;

@Entity
@Table(name = "role")
public class Role {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "role_id")
    private Integer roleId;

    @Column(name = "role_name", nullable = false, unique = true, length = 20)
    private String roleName;

    @Column(name = "description", length = 200)
    private String description;

    //Relation ManyToMany
    @ManyToMany(mappedBy = "roles")
    private List<Utilisateur> users;
    
    //Constructeur
    public Role() {
    }

    //Getter et Setter de Role

    public Integer getRole_id() {
        return roleId;
    }

    public void setRole_id(Integer roleId) {
        this.roleId = roleId;
    }

    public String getRole_name() {
            return roleName;
        }

    public void setRole_name(String roleName) {
       this.roleName = roleName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
    
    public List<Utilisateur> getUsers() {
        return users;
    }

    public void setUsers(List<Utilisateur> users) {
        this.users = users;
    }
}
