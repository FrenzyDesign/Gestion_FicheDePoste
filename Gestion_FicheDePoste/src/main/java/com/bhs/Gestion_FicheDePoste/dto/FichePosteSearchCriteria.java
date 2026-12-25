package com.bhs.Gestion_FicheDePoste.dto;

public class FichePosteSearchCriteria {
    private String intitulePoste;
    private String direction;
    private String departement;
    private String statut;
    private String competencesTechniques;
    private String competencesComportementales;

    public boolean isEmpty(){
        return (intitulePoste==null || intitulePoste.isBlank())
        && (direction==null || direction.isBlank())
        && (departement==null || departement.isBlank())
        && (statut==null || statut.isBlank())
        && (competencesTechniques==null || competencesTechniques.isBlank())
        && (competencesComportementales==null || competencesComportementales.isBlank());
    }
    
    public FichePosteSearchCriteria(){
        
    }

    public String getIntitulePoste() {
        return intitulePoste;
    }

    public void setIntitulePoste(String intitulePoste) {
        this.intitulePoste = intitulePoste;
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

    public String getStatut() {
        return statut;
    }
    
    public void setStatut(String statut) {
        this.statut = statut;
    }
    
    public String getCompetencesTechniques() {
        return competencesTechniques;
    }
    
    public void setCompetencesTechniques(String competencesTechniques) {
        this.competencesTechniques = competencesTechniques;
    }
    
    public String getCompetencesComportementales() {
        return competencesComportementales;
    }
    
    public void setCompetencesComportementales(String competencesComportementales) {
        this.competencesComportementales = competencesComportementales;
    }
}
