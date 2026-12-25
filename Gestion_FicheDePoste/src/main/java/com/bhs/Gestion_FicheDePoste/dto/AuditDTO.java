package com.bhs.Gestion_FicheDePoste.dto;

import java.time.LocalDateTime;

public class AuditDTO {
    private Integer auditId;
    private String action;
    private LocalDateTime dateAction;
    private String details;
    private String userNom;
    private String userRole;
    private Integer ficheId;
    private Integer ficheVersion;
    
    public Integer getAuditId() {
        return auditId;
    }
    public void setAuditId(Integer auditId) {
        this.auditId = auditId;
    }
    public String getAction() {
        return action;
    }
    public void setAction(String action) {
        this.action = action;
    }
    public LocalDateTime getDateAction() {
        return dateAction;
    }
    public void setDateAction(LocalDateTime dateAction) {
        this.dateAction = dateAction;
    }
    public String getDetails() {
        return details;
    }
    public void setDetails(String details) {
        this.details = details;
    }
    public String getUserNom() {
        return userNom;
    }
    public void setUserNom(String userNom) {
        this.userNom = userNom;
    }
    public String getUserRole() {
        return userRole;
    }
    public void setUserRole(String userRole) {
        this.userRole = userRole;
    }
    public Integer getFicheId() {
        return ficheId;
    }
    public void setFicheId(Integer ficheId) {
        this.ficheId = ficheId;
    }
    public Integer getFicheVersion() {
        return ficheVersion;
    }
    public void setFicheVersion(Integer ficheVersion) {
        this.ficheVersion = ficheVersion;
    }


}
