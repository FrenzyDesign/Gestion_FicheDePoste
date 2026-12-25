package com.bhs.Gestion_FicheDePoste.entity;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;

import jakarta.persistence.*;

@Entity
@Table(name = "Utilisateur")
public class Utilisateur {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Integer user_id;

    @Column(name = "username", nullable = false, length = 30)
    private String username;

    @Column(name = "email", nullable = false, unique = true, length = 50)
    private String email;
    
    @Column(name = "password", nullable = false, length = 60)
    private String password;

    @Column(name = "created_at")
    private LocalDateTime created_at;

    @Column(name = "updated_at")
    private LocalDateTime updated_at;

    // Un compte n'est jamais supprimé : il est désactivé, ce qui conserve l'historique (fiches, versions, audit)
    @Column(name = "actif", nullable = false, columnDefinition = "BOOLEAN DEFAULT TRUE")
    private boolean actif = true;
    //Relation ManyToMany (user_role)
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "user_role",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private List<Role> roles;

    //Relation OneToMany
   @JsonIgnore
    @OneToMany(mappedBy = "createur")
    private List<FichePoste> fichesCrees;

    @JsonIgnore
    @OneToMany(mappedBy = "validateur")
    private List<FichePoste> fichesValidees;

    @JsonIgnore
    @OneToMany(mappedBy = "approbateur")
    private List<FichePoste> fichesApprouvees;

    @JsonIgnore
    @OneToMany(mappedBy = "user")
    private List<Audit> audit;

    //Constructeur
    public Utilisateur() {
    }

    //Getters et Setters de Utilisateur
    public Integer getUser_id() {
        return user_id;
    }

    public void setUser_id(Integer user_id) {
        this.user_id = user_id;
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

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public LocalDateTime getCreated_at() {
        return created_at;
    }

    public void setCreated_at(LocalDateTime created_at) {
        this.created_at = created_at;
    }

    public LocalDateTime getUpdated_at() {
        return updated_at;
    }

    public void setUpdated_at(LocalDateTime updated_at) {
        this.updated_at = updated_at;
    }
    
    public List<Role> getRoles() {
        return roles;
    }

    public void setRoles(List<Role> roles) {
        this.roles = roles;
    }

    public List<FichePoste> getFichesCrees() {
        return fichesCrees;
    }

    public void setFichesCrees(List<FichePoste> fichesCrees) {
        this.fichesCrees = fichesCrees;
    }

    public List<FichePoste> getFichesValidees() {
        return fichesValidees;
    }

    public void setFichesValidees(List<FichePoste> fichesValidees) {
        this.fichesValidees = fichesValidees;
    }
    
    public List<FichePoste> getFichesApprouvees() {
        return fichesApprouvees;
    }

    public void setFichesApprouvees(List<FichePoste> fichesApprouvees) {
        this.fichesApprouvees = fichesApprouvees;
    }

    public List<Audit> getAudit() {
        return audit;
    }

    public void setAudit(List<Audit> audit) {
        this.audit = audit;
    }
}
