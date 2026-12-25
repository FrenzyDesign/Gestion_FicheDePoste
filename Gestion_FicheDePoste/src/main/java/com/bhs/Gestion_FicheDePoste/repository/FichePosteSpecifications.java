package com.bhs.Gestion_FicheDePoste.repository;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.bhs.Gestion_FicheDePoste.dto.FichePosteSearchCriteria;
import com.bhs.Gestion_FicheDePoste.entity.FichePoste;

import jakarta.persistence.criteria.Predicate;

public final class FichePosteSpecifications {

    private FichePosteSpecifications() { }

    public static Specification<FichePoste> fromCriteria(FichePosteSearchCriteria c) {
        return (root, query, cb) -> {
            List<Predicate> predicats = new ArrayList<>();
            if (c != null) {
                if (renseigne(c.getIntitulePoste()))
                    predicats.add(cb.like(cb.lower(root.<String>get("intitulePoste")), motif(c.getIntitulePoste()), '\\'));
                if (renseigne(c.getDirection()))
                    predicats.add(cb.equal(cb.lower(root.<String>get("direction")), minuscule(c.getDirection())));
                if (renseigne(c.getDepartement()))
                    predicats.add(cb.equal(cb.lower(root.<String>get("departement")), minuscule(c.getDepartement())));
                if (renseigne(c.getStatut()))
                    predicats.add(cb.equal(cb.lower(root.<String>get("statut")), minuscule(c.getStatut())));
                if (renseigne(c.getCompetencesTechniques()))
                    predicats.add(cb.like(cb.lower(root.<String>get("competencesTechniques")), motif(c.getCompetencesTechniques()), '\\'));
                if (renseigne(c.getCompetencesComportementales()))
                    predicats.add(cb.like(cb.lower(root.<String>get("competencesComportementales")), motif(c.getCompetencesComportementales()), '\\'));
            }
            return cb.and(predicats.toArray(new Predicate[0]));
        };
    }

    private static boolean renseigne(String s) { return s != null && !s.isBlank(); }
    private static String minuscule(String s) { return s.trim().toLowerCase(); }

    private static String motif(String saisie) {
        String v = minuscule(saisie).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + v + "%";
    }
}