package com.bhs.Gestion_FicheDePoste.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.bhs.Gestion_FicheDePoste.dto.FichePosteRequest;
import com.bhs.Gestion_FicheDePoste.dto.FichePosteSearchCriteria;
import com.bhs.Gestion_FicheDePoste.entity.Audit.AuditAction;
import com.bhs.Gestion_FicheDePoste.entity.FichePoste;
import com.bhs.Gestion_FicheDePoste.entity.StatutFiche;
import com.bhs.Gestion_FicheDePoste.entity.Utilisateur;
import com.bhs.Gestion_FicheDePoste.exception.BusinessRuleException;
import com.bhs.Gestion_FicheDePoste.exception.ForbiddenOperationException;
import com.bhs.Gestion_FicheDePoste.repository.AuditRepository;
import com.bhs.Gestion_FicheDePoste.repository.FichePosteRepository;
import com.bhs.Gestion_FicheDePoste.service.impl.FichePosteServiceImpl;

@ExtendWith(MockitoExtension.class)
class FichePosteServiceImplTest {

    @Mock private FichePosteRepository fichePosteRepository;
    @Mock private AuditRepository auditRepository;
    @Mock private AuditService auditService;
    @Mock private UtilisateurService utilisateurService;
    @Mock private FichePosteVersionService versionService;

    @InjectMocks private FichePosteServiceImpl service;

    private Utilisateur rh;
    private Utilisateur manager;
    private Utilisateur dch;

    @BeforeEach
    void setUp() {
        rh = utilisateur(1, "rh");
        manager = utilisateur(2, "manager");
        dch = utilisateur(3, "dch");
        lenient().when(fichePosteRepository.save(any(FichePoste.class))).thenAnswer(i -> i.getArgument(0));
    }

    // ---------- Création ----------

    @Test
    void creer_produitUnBrouillonVersion1_etEnregistreLeSnapshot() {
        autoriser(rh, "CREATE_FICHE");

        FichePoste fiche = service.create(requete("Analyste", null), rh);

        assertEquals(StatutFiche.BROUILLON, fiche.getStatutFiche());
        assertEquals(1, fiche.getVersion());
        assertEquals(rh, fiche.getCreateur());
        verify(versionService).enregistrerVersion(fiche, rh, null, null);
        verify(auditService).logAction(eq(AuditAction.CREATE_FICHE), eq(fiche), anyString());
    }

    @Test
    void creer_sansDroit_estRefuse_etLIncidentEstTrace() {
        assertThrows(ForbiddenOperationException.class, () -> service.create(requete("Analyste", null), rh));

        verify(auditService).logAccessDenied(anyString());
        verify(fichePosteRepository, never()).save(any(FichePoste.class));
    }

    // ---------- Modification et versions ----------

    @Test
    void modifier_unBrouillon_incrementeLaVersion_etEnregistreUnSnapshot() {
        FichePoste fiche = ficheExistante(StatutFiche.BROUILLON, 1);
        autoriser(rh, "EDIT_FICHE");

        FichePoste modifiee = service.update(1, requete("Analyste senior", null), rh);

        assertEquals(2, modifiee.getVersion());
        assertEquals("Analyste senior", modifiee.getIntitule_poste());
        assertEquals(StatutFiche.BROUILLON, modifiee.getStatutFiche());
        verify(versionService).enregistrerVersion(fiche, rh, null, StatutFiche.BROUILLON);
        verify(auditService).logAction(eq(AuditAction.EDIT_FICHE), eq(fiche), anyString());
    }

    @Test
    void modifier_sansChangement_neCreePasDeNouvelleVersion() {
        FichePoste fiche = ficheExistante(StatutFiche.BROUILLON, 1);
        autoriser(rh, "EDIT_FICHE");

        FichePoste resultat = service.update(1, requete("Analyste", null), rh);

        assertEquals(1, resultat.getVersion());
        verify(fichePosteRepository, never()).save(any(FichePoste.class));
        verify(versionService, never()).enregistrerVersion(any(), any(), any(), any());
    }

    @Test
    void modifier_uneFicheValideeSansMotif_estRefusee() {
        ficheExistante(StatutFiche.VALIDEE, 3);
        autoriser(rh, "EDIT_FICHE");

        assertThrows(BusinessRuleException.class, () -> service.update(1, requete("Analyste senior", null), rh));

        verify(versionService, never()).enregistrerVersion(any(), any(), any(), any());
    }

    @Test
    void modifier_uneFicheValideeAvecMotif_repasseEnBrouillon_etConserveLaVersionValidee() {
        FichePoste fiche = ficheExistante(StatutFiche.VALIDEE, 3);
        fiche.setValidateur(manager);
        fiche.setApprobateur(dch);
        autoriser(rh, "EDIT_FICHE");

        FichePoste modifiee = service.update(1, requete("Analyste senior", "Mise à jour des KPI"), rh);

        assertEquals(StatutFiche.BROUILLON, modifiee.getStatutFiche());
        assertEquals(4, modifiee.getVersion());
        assertNull(modifiee.getValidateur());
        assertNull(modifiee.getApprobateur());
        verify(versionService).enregistrerVersion(fiche, rh, "Mise à jour des KPI", StatutFiche.VALIDEE);
    }

    @Test
    void modifier_uneFicheEnValidation_estInterdite() {
        ficheExistante(StatutFiche.EN_VALIDATION, 2);
        autoriser(rh, "EDIT_FICHE");

        assertThrows(BusinessRuleException.class, () -> service.update(1, requete("Autre", "motif"), rh));
    }

    // ---------- Workflow ----------

    @Test
    void soumettre_unBrouillon_lePasseEnSoumise_etEffaceLAncienMotif() {
        FichePoste fiche = ficheExistante(StatutFiche.BROUILLON, 2);
        fiche.setMotif_refus("Préciser les KPI");
        autoriser(rh, "SUBMIT_FICHE");

        FichePoste resultat = service.soumettreFiche(1, rh);

        assertEquals(StatutFiche.SOUMISE, resultat.getStatutFiche());
        assertNull(resultat.getMotif_refus());
        verify(auditService).logAction(eq(AuditAction.SUBMIT_FICHE), eq(fiche), anyString());
    }

    @Test
    void soumettre_uneFicheDejaSoumise_estRefuse() {
        ficheExistante(StatutFiche.SOUMISE, 1);
        autoriser(rh, "SUBMIT_FICHE");

        assertThrows(BusinessRuleException.class, () -> service.soumettreFiche(1, rh));
    }

    @Test
    void soumettre_sansDroit_estRefuse() {
        assertThrows(ForbiddenOperationException.class, () -> service.soumettreFiche(1, manager));
    }

    @Test
    void valider_unBrouillonNonSoumis_estRefuse() {
        ficheExistante(StatutFiche.BROUILLON, 1);
        autoriser(manager, "VALIDATE_FICHE");

        assertThrows(BusinessRuleException.class, () -> service.validatedFiche(1, manager));
    }

    @Test
    void modifier_uneFicheSoumise_estInterdite() {
        ficheExistante(StatutFiche.SOUMISE, 1);
        autoriser(rh, "EDIT_FICHE");

        assertThrows(BusinessRuleException.class, () -> service.update(1, requete("Autre", null), rh));
    }

    @Test
    void modifier_avecUneVersionPerimee_estRefuse() {
        ficheExistante(StatutFiche.BROUILLON, 3);
        autoriser(rh, "EDIT_FICHE");

        // L'utilisateur a ouvert la version 2 ; un collègue a enregistré la version 3 entre-temps
        assertThrows(BusinessRuleException.class, () -> service.update(1, requete("Autre", null), rh, 2));
    }

    @Test
    void valider_fait_passerLaFicheEnValidation() {
        FichePoste fiche = ficheExistante(StatutFiche.SOUMISE, 1);
        autoriser(manager, "VALIDATE_FICHE");

        FichePoste resultat = service.validatedFiche(1, manager);

        assertEquals(StatutFiche.EN_VALIDATION, resultat.getStatutFiche());
        assertEquals(manager, fiche.getValidateur());
        verify(auditService).logAction(eq(AuditAction.VALIDATE_FICHE), eq(fiche), anyString());
    }

    @Test
    void valider_parLeCreateurDeLaFiche_estRefuse() {
        ficheExistante(StatutFiche.SOUMISE, 1);
        autoriser(rh, "VALIDATE_FICHE");

        assertThrows(BusinessRuleException.class, () -> service.validatedFiche(1, rh));
    }

    @Test
    void valider_uneFicheDejaEnValidation_estRefuse() {
        ficheExistante(StatutFiche.EN_VALIDATION, 1);
        autoriser(manager, "VALIDATE_FICHE");

        assertThrows(BusinessRuleException.class, () -> service.validatedFiche(1, manager));
    }

    @Test
    void approuver_fait_passerLaFicheEnValidee() {
        FichePoste fiche = ficheExistante(StatutFiche.EN_VALIDATION, 2);
        fiche.setValidateur(manager);
        autoriser(dch, "APPROVE_FICHE");

        FichePoste resultat = service.approvedFiche(1, dch);

        assertEquals(StatutFiche.VALIDEE, resultat.getStatutFiche());
        assertEquals(dch, fiche.getApprobateur());
    }

    @Test
    void approuver_uneFicheEnBrouillon_estRefuse() {
        ficheExistante(StatutFiche.BROUILLON, 1);
        autoriser(dch, "APPROVE_FICHE");

        assertThrows(BusinessRuleException.class, () -> service.approvedFiche(1, dch));
    }

    // ---------- Refus ----------

    @Test
    void refuser_parLaDirectionCH_passeEnRefuseeAvecMotif() {
        FichePoste fiche = ficheExistante(StatutFiche.EN_VALIDATION, 2);
        fiche.setValidateur(manager);
        autoriser(dch, "REJECT_FICHE", "APPROVE_FICHE");

        FichePoste resultat = service.refuserFiche(1, "Missions incomplètes", dch);

        assertEquals(StatutFiche.REFUSEE, resultat.getStatutFiche());
        assertEquals("Missions incomplètes", resultat.getMotif_refus());
        assertNull(resultat.getValidateur());
        verify(auditService).logAction(eq(AuditAction.REJECT_FICHE), eq(fiche), anyString());
    }

    @Test
    void refuser_parLeManagerUneFicheSoumise_passeEnRefusee() {
        ficheExistante(StatutFiche.SOUMISE, 1);
        autoriser(manager, "REJECT_FICHE", "VALIDATE_FICHE");

        FichePoste resultat = service.refuserFiche(1, "Préciser les KPI", manager);

        assertEquals(StatutFiche.REFUSEE, resultat.getStatutFiche());
        assertEquals("Préciser les KPI", resultat.getMotif_refus());
    }

    @Test
    void modifier_uneFicheRefusee_laRepasseEnBrouillon() {
        ficheExistante(StatutFiche.REFUSEE, 2);
        autoriser(rh, "EDIT_FICHE");

        FichePoste reprise = service.update(1, requete("Analyste senior", "Reprise"), rh);

        assertEquals(StatutFiche.BROUILLON, reprise.getStatutFiche());
        assertEquals(3, reprise.getVersion());
    }

    @Test
    void refuser_sansMotif_estRefuse() {
        autoriser(dch, "REJECT_FICHE");

        assertThrows(BusinessRuleException.class, () -> service.refuserFiche(1, "  ", dch));
    }

    @Test
    void refuser_parUnManagerUneFicheEnValidation_estInterdit() {
        ficheExistante(StatutFiche.EN_VALIDATION, 2);
        autoriser(manager, "REJECT_FICHE"); // pas APPROVE_FICHE : il ne peut pas refuser à ce stade

        assertThrows(ForbiddenOperationException.class, () -> service.refuserFiche(1, "Non", manager));
        verify(auditService).logAccessDenied(anyString());
    }

    @Test
    void refuser_uneFicheValidee_estRefuse() {
        ficheExistante(StatutFiche.VALIDEE, 3);
        autoriser(dch, "REJECT_FICHE");

        assertThrows(BusinessRuleException.class, () -> service.refuserFiche(1, "Non", dch));
    }

    // ---------- Archivage, suppression, recherche ----------

    @Test
    void archiver_uneFicheValidee_lArchive() {
        ficheExistante(StatutFiche.VALIDEE, 3);
        autoriser(rh, "ARCHIVE_FICHE");

        assertEquals(StatutFiche.ARCHIVEE, service.archiverFiche(1, rh).getStatutFiche());
    }

    @Test
    void archiver_unBrouillon_estRefuse() {
        ficheExistante(StatutFiche.BROUILLON, 1);
        autoriser(rh, "ARCHIVE_FICHE");

        assertThrows(BusinessRuleException.class, () -> service.archiverFiche(1, rh));
    }

    @Test
    void supprimer_unBrouillon_estUneSuppressionLogique() {
        FichePoste fiche = ficheExistante(StatutFiche.BROUILLON, 1);
        autoriser(rh, "EDIT_FICHE");

        service.deleteFiche(1, rh);

        assertEquals(StatutFiche.ARCHIVEE, fiche.getStatutFiche());
    }

    @Test
    void rechercher_sansDroit_estRefuse() {
        assertThrows(ForbiddenOperationException.class,
                () -> service.searchFiche(new FichePosteSearchCriteria(), rh));
    }

    // ---------- Outils de test ----------

    private void autoriser(Utilisateur u, String... permissions) {
        for (String p : permissions) {
            when(utilisateurService.hasPermission(u, p)).thenReturn(true);
        }
    }

    private FichePoste ficheExistante(StatutFiche statut, int version) {
        FichePoste f = new FichePoste();
        f.setFiche_id(1);
        f.setIntitule_poste("Analyste");
        f.setDirection("DSI");
        f.setStatutFiche(statut);
        f.setVersion(version);
        f.setCreateur(rh);
        when(fichePosteRepository.findById(1)).thenReturn(Optional.of(f));
        return f;
    }

    private static Utilisateur utilisateur(int id, String nom) {
        Utilisateur u = new Utilisateur();
        u.setUser_id(id);
        u.setUsername(nom);
        return u;
    }

    private static FichePosteRequest requete(String intitule, String motif) {
        return new FichePosteRequest(intitule, "DSI", null, null, null, null, null, null,
                null, null, null, null, null, null, null, motif);
    }
}
