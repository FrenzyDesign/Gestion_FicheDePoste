package com.bhs.Gestion_FicheDePoste.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StatutFicheTest {

    @Test
    void leWorkflowNominalEstAutorise() {
        assertTrue(StatutFiche.BROUILLON.peutPasserA(StatutFiche.EN_VALIDATION));
        assertTrue(StatutFiche.EN_VALIDATION.peutPasserA(StatutFiche.VALIDEE));
        assertTrue(StatutFiche.VALIDEE.peutPasserA(StatutFiche.ARCHIVEE));
    }

    @Test
    void leRefusMeneAReFuseeEtLaRepriseEtLaRevisionAuBrouillon() {
        assertTrue(StatutFiche.BROUILLON.peutPasserA(StatutFiche.REFUSEE));
        assertTrue(StatutFiche.EN_VALIDATION.peutPasserA(StatutFiche.REFUSEE));
        assertTrue(StatutFiche.REFUSEE.peutPasserA(StatutFiche.BROUILLON));
        assertTrue(StatutFiche.VALIDEE.peutPasserA(StatutFiche.BROUILLON));
        assertFalse(StatutFiche.EN_VALIDATION.peutPasserA(StatutFiche.BROUILLON));
        assertFalse(StatutFiche.REFUSEE.peutPasserA(StatutFiche.EN_VALIDATION));
    }

    @Test
    void lesSautsEtLesRetoursInterditsSontRefuses() {
        assertFalse(StatutFiche.BROUILLON.peutPasserA(StatutFiche.VALIDEE));
        assertFalse(StatutFiche.EN_VALIDATION.peutPasserA(StatutFiche.ARCHIVEE));
        assertFalse(StatutFiche.ARCHIVEE.peutPasserA(StatutFiche.BROUILLON));
    }

    @Test
    void leLibelleStockeEnBaseSeConvertitEnStatut() {
        assertEquals(StatutFiche.EN_VALIDATION, StatutFiche.fromLabel("En validation"));
        assertEquals(StatutFiche.VALIDEE, StatutFiche.fromLabel("Validée"));
        assertThrows(IllegalArgumentException.class, () -> StatutFiche.fromLabel("Inconnu"));
    }
}
