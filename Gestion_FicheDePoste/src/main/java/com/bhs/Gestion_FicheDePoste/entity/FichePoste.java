package com.bhs.Gestion_FicheDePoste.entity;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;

import jakarta.persistence.*;

@Entity
@Table(name = "ficheposte")
public class FichePoste {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "fiche_id")
    private Integer fiche_id;

    @Column(name = "intitule_poste", nullable = false, length = 50)
    private String intitulePoste;

    @Column(name = "direction", length = 50)
    private String direction;

    @Column(name = "departement", length = 50)
    private String departement;

    @Column(name = "service", length = 50)
    private String service;

    @Column(name = "rattachement_hierarchique", length = 40)
    private String rattachement_hierarchique;

    @Column(name = "mission_principale", length = 500)
    private String mission_principale;

    @Column(name = "activites_detaillees", length = 1000)
    private String activites_detaillees;

    @Column(name = "responsabilites", length = 1000)
    private String responsabilites;

    @Column(name = "competences_techniques", length = 1000)
    private String competencesTechniques;

    @Column(name = "competences_comportementales", length = 1000)
    private String competencesComportementales;

    @Column(name = "niveau_etudes", length = 50)
    private String niveau_etudes;

    @Column(name = "experience_minimale", length = 50)
    private String experience_minimale;

    @Column(name = "certifications", length = 255)
    private String certifications;

    @Column(name = "kpis", length = 255)
    private String kpis;

    @Column(name = "risques", length = 255)
    private String risques;

    @Column(name = "statut", nullable = false, length = 20)
    private String statut;

    @Column(name = "version", nullable = false)
    private Integer version;

    @Column(name = "motif_refus", length = 255)
    private String motif_refus;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime created_at;

    @Column(name = "updated_at")
    private LocalDateTime updated_at;

    // Relation ManyToOne
    @ManyToOne
    @JoinColumn(name = "created_by")
    @JsonBackReference
    private Utilisateur createur;

    @ManyToOne
    @JoinColumn(name = "validated_by")
    @JsonBackReference
    private Utilisateur validateur;

    @ManyToOne
    @JoinColumn(name = "approved_by")
    @JsonBackReference
    private Utilisateur approbateur;

    // Relation OneToMany
    @OneToMany(mappedBy = "fiche")
    @JsonManagedReference
    private List<Audit> audit;

    // Constructeur
    public FichePoste() {
    }

    // Getters and setters de FichePoste
    public Integer getFiche_id() {
        return fiche_id;
    }

    public void setFiche_id(Integer fiche_id) {
        this.fiche_id = fiche_id;
    }

    public String getIntitule_poste() {
        return intitulePoste;
    }

    public void setIntitule_poste(String intitule_poste) {
        this.intitulePoste = intitule_poste;
    }

    public String getDirection() {
        return direction;
    }

    public void setDirection(String direction) {
        this.direction = direction;
    }

    public String getDepartement() {
        return departement;
    }

    public void setDepartement(String departement) {
        this.departement = departement;
    }

    public String getService() {
        return service;
    }

    public void setService(String service) {
        this.service = service;
    }

    public String getRattachement_hierarchique() {
        return rattachement_hierarchique;
    }

    public void setRattachement_hierarchique(String rattachement_hierarchique) {
        this.rattachement_hierarchique = rattachement_hierarchique;
    }

    public String getMission_principale() {
        return mission_principale;
    }

    public void setMission_principale(String mission_principale) {
        this.mission_principale = mission_principale;
    }

    public String getActivites_detaillees() {
        return activites_detaillees;
    }

    public void setActivites_detaillees(String activites_detaillees) {
        this.activites_detaillees = activites_detaillees;
    }

    public String getResponsabilites() {
        return responsabilites;
    }

    public void setResponsabilites(String responsabilites) {
        this.responsabilites = responsabilites;
    }

    public String getCompetences_techniques() {
        return competencesTechniques;
    }

    public void setCompetences_techniques(String competencesTechniques) {
        this.competencesTechniques = competencesTechniques;
    }

    public String getCompetences_comportementales() {
        return competencesComportementales;
    }

    public void setCompetences_comportementales(String competencesComportementales) {
        this.competencesComportementales = competencesComportementales;
    }

    public String getNiveau_etudes() {
        return niveau_etudes;
    }

    public void setNiveau_etudes(String niveau_etudes) {
        this.niveau_etudes = niveau_etudes;
    }

    public String getExperience_minimale() {
        return experience_minimale;
    }

    public void setExperience_minimale(String experience_minimale) {
        this.experience_minimale = experience_minimale;
    }

    public String getCertifications() {
        return certifications;
    }

    public void setCertifications(String certifications) {
        this.certifications = certifications;
    }

    public String getKpis() {
        return kpis;
    }

    public void setKpis(String kpis) {
        this.kpis = kpis;
    }

    public String getRisques() {
        return risques;
    }

    public void setRisques(String risques) {
        this.risques = risques;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public StatutFiche getStatutFiche() {
        return StatutFiche.fromLabel(statut);
    }

    public void setStatutFiche(StatutFiche statutFiche) {
        this.statut = statutFiche.getLabel();
    }

    public String getMotif_refus() {
        return motif_refus;
    }

    public void setMotif_refus(String motif_refus) {
        this.motif_refus = motif_refus;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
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

    public Utilisateur getCreateur() {
        return createur;
    }

    public void setCreateur(Utilisateur createur) {
        this.createur = createur;
    }

    public Utilisateur getValidateur() {
        return validateur;
    }

    public void setValidateur(Utilisateur validateur) {
        this.validateur = validateur;
    }

    public Utilisateur getApprobateur() {
        return approbateur;
    }

    public void setApprobateur(Utilisateur approbateur) {
        this.approbateur = approbateur;
    }

    public List<Audit> getAudit() {
        return audit;
    }

    public void setAudit(List<Audit> audit) {
        this.audit = audit;
    }

}
