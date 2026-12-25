package com.bhs.Gestion_FicheDePoste.entity;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonBackReference;

import jakarta.persistence.*;

@Entity
@Table(name="audit")
public class Audit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="audit_id")
    private Integer audit_id;

    @Enumerated(EnumType.STRING)
    @Column(name="action",length = 50)
    private AuditAction action;

    @Column(name="date_action")
    private LocalDateTime dateAction;
    
    @Column(name="details", length = 255)
    private String details;

    @Column(name="fiche_version")
    private Integer fiche_version;

    
    //Relation ManyToOne
    @ManyToOne
    @JoinColumn(name = "user_id")
    @JsonBackReference
    private Utilisateur user;
    
    @ManyToOne
    @JoinColumn(name = "fiche_id")
    @JsonBackReference
    private FichePoste fiche;
    
    //Enumeration
    public enum AuditAction{
        CREATE_FICHE,
        EDIT_FICHE,
        SUBMIT_FICHE,
        VALIDATE_FICHE,
        APPROVE_FICHE,
        ARCHIVE_FICHE,
        REJECT_FICHE,
        
        EXPORT_PDF,
        EXPORT_EXCEL,
        
        LOGIN_SUCCESS,
        LOGIN_FAILED,
        ACCESS_DENIED,

        USER_DISABLED,
        USER_ENABLED
    }
    //Constructeur
    public Audit() {
    }
    
    //Getters et Setters de Audit
    public Integer getAudit_id() {
        return audit_id;
    }

    public void setAudit_id(Integer audit_id) {
        this.audit_id = audit_id;
    }
    
    public AuditAction getAction() {
        return action;
    }

    public void setAction(AuditAction action) {
        this.action = action;
    }
    
    public LocalDateTime getDate_action() {
        return dateAction;
    }
    
    public void setDate_action(LocalDateTime dateAction) {
        this.dateAction = dateAction;
    }
    
    public String getDetails() {
        return details;
    }
    
    public void setDetails(String details) {
        this.details = details;
    }
    
    public Integer getFiche_version() {
        return fiche_version;
    }

    public void setFiche_version(Integer fiche_version) {
        this.fiche_version = fiche_version;
    }

    public Utilisateur getUser() {
        return user;
    }

    public void setUser(Utilisateur user) {
        this.user = user;
    }

    public FichePoste getFiche() {
        return fiche;
    }

    public void setFiche(FichePoste fiche) {
        this.fiche = fiche;
    }    
    
}
