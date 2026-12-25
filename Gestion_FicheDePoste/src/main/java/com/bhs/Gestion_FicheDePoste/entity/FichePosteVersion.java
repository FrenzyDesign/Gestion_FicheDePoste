package com.bhs.Gestion_FicheDePoste.entity;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.*;

@Entity
@Immutable
@Table(name = "fiche_poste_version",
       uniqueConstraints = @UniqueConstraint(name = "uk_fiche_numero_version",
                                             columnNames = {"fiche_id", "numero_version"}))
public class FichePosteVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "version_id")
    private Integer version_id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fiche_id", nullable = false, updatable = false)
    private FichePoste fiche;

    @Column(name = "numero_version", nullable = false, updatable = false)
    private Integer numero_version;

    @Column(name = "intitule_poste", nullable = false, length = 50, updatable = false)
    private String intitule_poste;
    @Column(name = "direction", length = 50, updatable = false)
    private String direction;
    @Column(name = "departement", length = 50, updatable = false)
    private String departement;
    @Column(name = "service", length = 50, updatable = false)
    private String service;
    @Column(name = "rattachement_hierarchique", length = 40, updatable = false)
    private String rattachement_hierarchique;
    @Column(name = "mission_principale", length = 500, updatable = false)
    private String mission_principale;
    @Column(name = "activites_detaillees", length = 1000, updatable = false)
    private String activites_detaillees;
    @Column(name = "responsabilites", length = 1000, updatable = false)
    private String responsabilites;
    @Column(name = "competences_techniques", length = 1000, updatable = false)
    private String competences_techniques;
    @Column(name = "competences_comportementales", length = 1000, updatable = false)
    private String competences_comportementales;
    @Column(name = "niveau_etudes", length = 50, updatable = false)
    private String niveau_etudes;
    @Column(name = "experience_minimale", length = 50, updatable = false)
    private String experience_minimale;
    @Column(name = "certifications", length = 255, updatable = false)
    private String certifications;
    @Column(name = "kpis", length = 255, updatable = false)
    private String kpis;
    @Column(name = "risques", length = 255, updatable = false)
    private String risques;

    @ManyToOne
    @JoinColumn(name = "auteur_id", updatable = false)
    private Utilisateur auteur;

    @Column(name = "date_version", nullable = false, updatable = false)
    private LocalDateTime date_version;

    @Column(name = "motif_modification", length = 255, updatable = false)
    private String motif_modification;

    /** Statut de la fiche juste avant cette modification (null pour la création). */
    @Column(name = "statut_avant", length = 20, updatable = false)
    private String statut_avant;

    protected FichePosteVersion() { }

    public static FichePosteVersion snapshotOf(FichePoste f, Utilisateur auteur, String motif, StatutFiche statutAvant) {
        FichePosteVersion v = new FichePosteVersion();
        v.fiche = f;
        v.numero_version = f.getVersion();
        v.intitule_poste = f.getIntitule_poste();
        v.direction = f.getDirection();
        v.departement = f.getDepartement();
        v.service = f.getService();
        v.rattachement_hierarchique = f.getRattachement_hierarchique();
        v.mission_principale = f.getMission_principale();
        v.activites_detaillees = f.getActivites_detaillees();
        v.responsabilites = f.getResponsabilites();
        v.competences_techniques = f.getCompetences_techniques();
        v.competences_comportementales = f.getCompetences_comportementales();
        v.niveau_etudes = f.getNiveau_etudes();
        v.experience_minimale = f.getExperience_minimale();
        v.certifications = f.getCertifications();
        v.kpis = f.getKpis();
        v.risques = f.getRisques();
        v.auteur = auteur;
        v.date_version = LocalDateTime.now();
        v.motif_modification = motif;
        v.statut_avant = statutAvant == null ? null : statutAvant.getLabel();
        return v;
    }

    public Map<String, String> contenu() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("intitule_poste", intitule_poste);
        m.put("direction", direction);
        m.put("departement", departement);
        m.put("service", service);
        m.put("rattachement_hierarchique", rattachement_hierarchique);
        m.put("mission_principale", mission_principale);
        m.put("activites_detaillees", activites_detaillees);
        m.put("responsabilites", responsabilites);
        m.put("competences_techniques", competences_techniques);
        m.put("competences_comportementales", competences_comportementales);
        m.put("niveau_etudes", niveau_etudes);
        m.put("experience_minimale", experience_minimale);
        m.put("certifications", certifications);
        m.put("kpis", kpis);
        m.put("risques", risques);
        return m;
    }

    public Integer getVersion_id() { return version_id; }
    public FichePoste getFiche() { return fiche; }
    public Integer getNumero_version() { return numero_version; }
    public String getIntitule_poste() { return intitule_poste; }
    public String getDirection() { return direction; }
    public String getDepartement() { return departement; }
    public String getService() { return service; }
    public String getRattachement_hierarchique() { return rattachement_hierarchique; }
    public String getMission_principale() { return mission_principale; }
    public String getActivites_detaillees() { return activites_detaillees; }
    public String getResponsabilites() { return responsabilites; }
    public String getCompetences_techniques() { return competences_techniques; }
    public String getCompetences_comportementales() { return competences_comportementales; }
    public String getNiveau_etudes() { return niveau_etudes; }
    public String getExperience_minimale() { return experience_minimale; }
    public String getCertifications() { return certifications; }
    public String getKpis() { return kpis; }
    public String getRisques() { return risques; }
    public Utilisateur getAuteur() { return auteur; }
    public LocalDateTime getDate_version() { return date_version; }
    public String getMotif_modification() { return motif_modification; }
    public String getStatut_avant() { return statut_avant; }
}