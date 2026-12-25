package com.bhs.Gestion_FicheDePoste.entity;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Statuts possibles d'une fiche de poste et machine à états du workflow.
 * Le libellé est la valeur stockée en base (colonne "statut"), ce qui garde
 * la compatibilité avec les données et le frontend existants.
 */
public enum StatutFiche {
    BROUILLON("Brouillon"),
    SOUMISE("Soumise"),
    EN_VALIDATION("En validation"),
    REFUSEE("Refusée"),
    VALIDEE("Validée"),
    ARCHIVEE("Archivée");

    // Transitions autorisées : statut courant -> statuts atteignables
    private static final Map<StatutFiche, Set<StatutFiche>> TRANSITIONS = new EnumMap<>(StatutFiche.class);

    static {
        TRANSITIONS.put(BROUILLON, EnumSet.of(SOUMISE, ARCHIVEE));      // SOUMISE = soumission par le RH ; ARCHIVEE = suppression logique
        TRANSITIONS.put(SOUMISE, EnumSet.of(EN_VALIDATION, REFUSEE));   // validation ou refus par le manager
        TRANSITIONS.put(EN_VALIDATION, EnumSet.of(VALIDEE, REFUSEE)); // approbation ou refus par la Direction CH
        TRANSITIONS.put(REFUSEE, EnumSet.of(BROUILLON, ARCHIVEE)); // BROUILLON = reprise par le RH
        TRANSITIONS.put(VALIDEE, EnumSet.of(ARCHIVEE, BROUILLON));      // BROUILLON = nouvelle révision
        TRANSITIONS.put(ARCHIVEE, EnumSet.noneOf(StatutFiche.class));
    }

    private final String label;

    StatutFiche(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean peutPasserA(StatutFiche cible) {
        return TRANSITIONS.get(this).contains(cible);
    }

    public static StatutFiche fromLabel(String label) {
        for (StatutFiche s : values()) {
            if (s.label.equalsIgnoreCase(label)) {
                return s;
            }
        }
        throw new IllegalArgumentException("Statut inconnu : " + label);
    }
}
