package com.bhs.Gestion_FicheDePoste.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bhs.Gestion_FicheDePoste.dto.FichePosteRequest;
import com.bhs.Gestion_FicheDePoste.dto.FichePosteSearchCriteria;
import com.bhs.Gestion_FicheDePoste.entity.Audit;
import com.bhs.Gestion_FicheDePoste.entity.Audit.AuditAction;
import com.bhs.Gestion_FicheDePoste.entity.FichePoste;
import com.bhs.Gestion_FicheDePoste.entity.StatutFiche;
import com.bhs.Gestion_FicheDePoste.entity.Utilisateur;
import com.bhs.Gestion_FicheDePoste.exception.BusinessRuleException;
import com.bhs.Gestion_FicheDePoste.exception.ForbiddenOperationException;
import com.bhs.Gestion_FicheDePoste.exception.ResourceNotFoundException;
import com.bhs.Gestion_FicheDePoste.repository.AuditRepository;
import com.bhs.Gestion_FicheDePoste.repository.FichePosteRepository;
import com.bhs.Gestion_FicheDePoste.repository.FichePosteSpecifications;
import com.bhs.Gestion_FicheDePoste.service.AuditService;
import com.bhs.Gestion_FicheDePoste.service.FichePosteService;
import com.bhs.Gestion_FicheDePoste.service.FichePosteVersionService;
import com.bhs.Gestion_FicheDePoste.service.UtilisateurService;

@Service
@Transactional
public class FichePosteServiceImpl implements FichePosteService {

    private static final int LONGUEUR_MAX_MOTIF_AUDIT = 150;

    private final FichePosteRepository fichePosteRepository;
    private final AuditRepository auditRepository;
    private final AuditService auditService;
    private final UtilisateurService utilisateurService;
    private final FichePosteVersionService versionService;

    public FichePosteServiceImpl(FichePosteRepository fichePosteRepository,
                                 AuditRepository auditRepository,
                                 AuditService auditService,
                                 UtilisateurService utilisateurService,
                                 FichePosteVersionService versionService) {
        this.fichePosteRepository = fichePosteRepository;
        this.auditRepository = auditRepository;
        this.auditService = auditService;
        this.utilisateurService = utilisateurService;
        this.versionService = versionService;
    }

    // ================= Création =================
    @Override
    public FichePoste create(FichePosteRequest request, Utilisateur user) {
        requirePermission(user, "CREATE_FICHE", "créer une fiche");

        FichePoste fiche = new FichePoste();
        appliquer(fiche, request);
        fiche.setStatutFiche(StatutFiche.BROUILLON);
        fiche.setVersion(1);
        fiche.setCreateur(user);
        fiche.setCreated_at(LocalDateTime.now());

        FichePoste saved = fichePosteRepository.save(fiche);
        // Version 1 : instantané complet de la fiche
        versionService.enregistrerVersion(saved, user, request.motif_modification(), null);
        auditService.logAction(AuditAction.CREATE_FICHE, saved, "Création par : " + user.getUsername());
        return saved;
    }

    // ================= Modification =================
    @Override
    public FichePoste update(Integer ficheId, FichePosteRequest request, Utilisateur user) {
        return update(ficheId, request, user, null);
    }

    @Override
    public FichePoste update(Integer ficheId, FichePosteRequest request, Utilisateur user, Integer versionAttendue) {
        requirePermission(user, "EDIT_FICHE", "modifier une fiche");
        FichePoste fiche = trouver(ficheId);

        // Modifications simultanées : la fiche a changé depuis que l'utilisateur l'a ouverte
        if (versionAttendue != null && !versionAttendue.equals(fiche.getVersion())) {
            throw new BusinessRuleException("La fiche a été modifiée par un autre utilisateur (version "
                    + fiche.getVersion() + "). Rechargez-la avant de la modifier.");
        }

        StatutFiche avant = fiche.getStatutFiche();
        if (avant != StatutFiche.BROUILLON && avant != StatutFiche.VALIDEE && avant != StatutFiche.REFUSEE) {
            throw new BusinessRuleException(
                    "Une fiche « " + avant.getLabel() + " » ne peut pas être modifiée.");
        }
        if (avant == StatutFiche.VALIDEE && estVide(request.motif_modification())) {
            throw new BusinessRuleException(
                    "Un motif de modification est obligatoire pour modifier une fiche validée.");
        }

        boolean modifie = appliquer(fiche, request);
        // Le RH reprend une fiche refusée : elle redevient Brouillon, même si le texte est inchangé
        if (avant == StatutFiche.REFUSEE) {
            modifie = true;
        }
        if (!modifie) {
            return fiche; // rien n'a changé : pas de nouvelle version
        }

        if (avant == StatutFiche.VALIDEE) {
            // La version validée reste consultable dans l'historique ; la fiche repasse en brouillon
            fiche.setStatutFiche(StatutFiche.BROUILLON);
            fiche.setValidateur(null);
            fiche.setApprobateur(null);
        } else if (avant == StatutFiche.REFUSEE) {
            // Reprise après refus : Brouillon (le motif de refus reste affiché jusqu'à la nouvelle soumission)
            fiche.setStatutFiche(StatutFiche.BROUILLON);
            fiche.setValidateur(null);
            fiche.setApprobateur(null);
        }
        fiche.setVersion(fiche.getVersion() + 1);
        fiche.setUpdated_at(LocalDateTime.now());

        FichePoste saved = fichePosteRepository.save(fiche);
        versionService.enregistrerVersion(saved, user, request.motif_modification(), avant);

        String details = "Modification par : " + user.getUsername() + " (version " + saved.getVersion() + ")";
        if (!estVide(request.motif_modification())) {
            details += " - motif : " + abreger(request.motif_modification());
        }
        auditService.logAction(AuditAction.EDIT_FICHE, saved, details);
        return saved;
    }

    // ================= Workflow =================
    // Brouillon --(RH)--> Soumise --(manager)--> En validation --(Direction CH)--> Validée --(RH)--> Archivée
    // Refus : Soumise (manager) ou En validation (Direction CH) -> Refusée avec motif ; le RH la reprend -> Brouillon

    @Override
    public FichePoste soumettreFiche(Integer ficheId, Utilisateur user) {
        requirePermission(user, "SUBMIT_FICHE", "soumettre une fiche");
        FichePoste fiche = trouver(ficheId);
        verifierTransition(fiche, StatutFiche.SOUMISE, "Seules les fiches en Brouillon peuvent être soumises");
        fiche.setStatutFiche(StatutFiche.SOUMISE);
        fiche.setMotif_refus(null); // le motif d'un refus précédent a été traité par la nouvelle version
        fiche.setUpdated_at(LocalDateTime.now());

        FichePoste saved = fichePosteRepository.save(fiche);
        auditService.logAction(AuditAction.SUBMIT_FICHE, saved, "Soumise par : " + user.getUsername());
        return saved;
    }

    @Override
    public FichePoste validatedFiche(Integer ficheId, Utilisateur user) {
        requirePermission(user, "VALIDATE_FICHE", "valider une fiche");
        FichePoste fiche = trouver(ficheId);
        verifierTransition(fiche, StatutFiche.EN_VALIDATION, "Seules les fiches soumises peuvent être validées");
        if (memeUtilisateur(fiche.getCreateur(), user)) {
            throw new BusinessRuleException("Le validateur ne peut pas être le créateur de la fiche.");
        }
        fiche.setStatutFiche(StatutFiche.EN_VALIDATION);
        fiche.setValidateur(user);
        fiche.setMotif_refus(null);

        FichePoste saved = fichePosteRepository.save(fiche);
        auditService.logAction(AuditAction.VALIDATE_FICHE, saved, "Validée par : " + user.getUsername());
        return saved;
    }

    @Override
    public FichePoste approvedFiche(Integer ficheId, Utilisateur user) {
        requirePermission(user, "APPROVE_FICHE", "approuver une fiche");
        FichePoste fiche = trouver(ficheId);
        verifierTransition(fiche, StatutFiche.VALIDEE, "Seules les fiches en validation peuvent être approuvées");
        if (memeUtilisateur(fiche.getCreateur(), user) || memeUtilisateur(fiche.getValidateur(), user)) {
            throw new BusinessRuleException("L'approbateur doit être différent du créateur et du validateur.");
        }
        fiche.setStatutFiche(StatutFiche.VALIDEE);
        fiche.setApprobateur(user);
        fiche.setMotif_refus(null);

        FichePoste saved = fichePosteRepository.save(fiche);
        auditService.logAction(AuditAction.APPROVE_FICHE, saved, "Approuvée par : " + user.getUsername());
        return saved;
    }

    @Override
    public FichePoste refuserFiche(Integer ficheId, String motif, Utilisateur user) {
        requirePermission(user, "REJECT_FICHE", "refuser une fiche");
        if (estVide(motif)) {
            throw new BusinessRuleException("Le motif du refus est obligatoire.");
        }
        FichePoste fiche = trouver(ficheId);
        StatutFiche statut = fiche.getStatutFiche();

        // Chaque étape de contrôle ne peut refuser que ce qui lui est soumis
        if (statut == StatutFiche.SOUMISE) {
            requirePermission(user, "VALIDATE_FICHE", "refuser une fiche soumise");
        } else if (statut == StatutFiche.EN_VALIDATION) {
            requirePermission(user, "APPROVE_FICHE", "refuser une fiche en validation");
        } else {
            throw new BusinessRuleException(
                    "Seules les fiches Soumises ou En validation peuvent être refusées. Statut actuel : "
                            + statut.getLabel());
        }

        fiche.setStatutFiche(StatutFiche.REFUSEE);
        fiche.setValidateur(null);
        fiche.setMotif_refus(motif.strip());

        FichePoste saved = fichePosteRepository.save(fiche);
        auditService.logAction(AuditAction.REJECT_FICHE, saved,
                "Refusée par : " + user.getUsername() + " (statut : " + statut.getLabel()
                        + ") - motif : " + abreger(motif));
        return saved;
    }

    @Override
    public FichePoste archiverFiche(Integer ficheId, Utilisateur user) {
        requirePermission(user, "ARCHIVE_FICHE", "archiver une fiche");
        FichePoste fiche = trouver(ficheId);
        if (fiche.getStatutFiche() != StatutFiche.VALIDEE) {
            throw new BusinessRuleException("Seule une fiche validée peut être archivée. Statut actuel : "
                    + fiche.getStatutFiche().getLabel());
        }
        fiche.setStatutFiche(StatutFiche.ARCHIVEE);

        FichePoste saved = fichePosteRepository.save(fiche);
        auditService.logAction(AuditAction.ARCHIVE_FICHE, saved, "Archivée par : " + user.getUsername());
        return saved;
    }

    // Suppression logique : seule une fiche en brouillon peut être "supprimée" (elle passe en Archivée)
    @Override
    public void deleteFiche(Integer ficheId, Utilisateur user) {
        requirePermission(user, "EDIT_FICHE", "supprimer une fiche");
        FichePoste fiche = trouver(ficheId);
        if (fiche.getStatutFiche() != StatutFiche.BROUILLON && fiche.getStatutFiche() != StatutFiche.REFUSEE) {
            throw new BusinessRuleException("Seule une fiche en Brouillon ou Refusée peut être supprimée.");
        }
        fiche.setStatutFiche(StatutFiche.ARCHIVEE);

        FichePoste saved = fichePosteRepository.save(fiche);
        auditService.logAction(AuditAction.ARCHIVE_FICHE, saved, "Supprimée (suppression logique) par : " + user.getUsername());
    }

    // ================= Consultation / recherche =================
    @Override
    @Transactional(readOnly = true)
    public List<FichePoste> searchFiche(FichePosteSearchCriteria critere, Utilisateur user) {
        requirePermission(user, "SEARCH_FICHE", "rechercher des fiches");
        return fichePosteRepository.findAll(FichePosteSpecifications.fromCriteria(critere)
                .and(visibilite(user)));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<FichePoste> searchFichePage(FichePosteSearchCriteria critere, Pageable pageable, Utilisateur user) {
        requirePermission(user, "SEARCH_FICHE", "rechercher des fiches");
        return fichePosteRepository.findAll(FichePosteSpecifications.fromCriteria(critere)
                .and(visibilite(user)), pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public FichePoste consulterFiche(Integer id, Utilisateur user) {
        requirePermission(user, "VIEW_FICHE", "consulter une fiche");
        return verifierVisible(trouver(id), user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Audit> consulterHistorique(Integer ficheId, Utilisateur user) {
        requirePermission(user, "VIEW_HISTORY", "consulter l'historique d'une fiche");
        return auditRepository.findByFicheId(ficheId);
    }

    @Override
    @Transactional(readOnly = true)
    public FichePoste getFicheById(Integer ficheid, Utilisateur user) {
        requirePermission(user, "VIEW_FICHE", "voir une fiche");
        return verifierVisible(trouver(ficheid), user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FichePoste> getAllFiches(Utilisateur user) {
        requirePermission(user, "VIEW_FICHE", "voir les fiches");
        return fichePosteRepository.findAll(visibilite(user));
    }

    // ================= Méthodes utilitaires =================

    /** Profils en lecture seule (AGENT, AUDIT) : ils ne voient que les fiches Validées. */
    private boolean estLectureSeule(Utilisateur user) {
        return utilisateurService.hasPermission(user, "READ_ONLY")
                && !utilisateurService.hasPermission(user, "CREATE_FICHE")
                && !utilisateurService.hasPermission(user, "VALIDATE_FICHE")
                && !utilisateurService.hasPermission(user, "APPROVE_FICHE");
    }

    /** Filtre de visibilité appliqué côté serveur à toutes les lectures. */
    private Specification<FichePoste> visibilite(Utilisateur user) {
        if (!estLectureSeule(user)) {
            return (root, query, cb) -> cb.conjunction();
        }
        return (root, query, cb) -> cb.equal(root.<String>get("statut"), StatutFiche.VALIDEE.getLabel());
    }

    private FichePoste verifierVisible(FichePoste fiche, Utilisateur user) {
        if (estLectureSeule(user) && fiche.getStatutFiche() != StatutFiche.VALIDEE) {
            throw new ResourceNotFoundException("Fiche introuvable : " + fiche.getFiche_id());
        }
        return fiche;
    }

    /** Vérifie le droit ; en cas de refus, trace l'incident (transaction indépendante) puis lève une 403. */
    private void requirePermission(Utilisateur user, String permission, String action) {
        if (!utilisateurService.hasPermission(user, permission)) {
            auditService.logAccessDenied("Tentative de " + action + " par : " + user.getUsername());
            throw new ForbiddenOperationException("Vous n'avez pas le droit de " + action + ".");
        }
    }

    private FichePoste trouver(Integer ficheId) {
        return fichePosteRepository.findById(ficheId)
                .orElseThrow(() -> new ResourceNotFoundException("Fiche introuvable : " + ficheId));
    }

    private void verifierTransition(FichePoste fiche, StatutFiche cible, String message) {
        if (!fiche.getStatutFiche().peutPasserA(cible)) {
            throw new BusinessRuleException(message + ". Statut actuel : " + fiche.getStatutFiche().getLabel());
        }
    }

    private static boolean memeUtilisateur(Utilisateur a, Utilisateur b) {
        return a != null && b != null && Objects.equals(a.getUser_id(), b.getUser_id());
    }

    private static boolean estVide(String s) {
        return s == null || s.isBlank();
    }

    private static String abreger(String s) {
        String t = s.strip();
        return t.length() <= LONGUEUR_MAX_MOTIF_AUDIT ? t : t.substring(0, LONGUEUR_MAX_MOTIF_AUDIT) + "...";
    }

    /** Copie les champs renseignés de la requête dans la fiche ; renvoie true si au moins un champ a changé. */
    private boolean appliquer(FichePoste f, FichePosteRequest r) {
        boolean c = false;
        c |= maj(r.intitule_poste(), f.getIntitule_poste(), f::setIntitule_poste);
        c |= maj(r.direction(), f.getDirection(), f::setDirection);
        c |= maj(r.departement(), f.getDepartement(), f::setDepartement);
        c |= maj(r.service(), f.getService(), f::setService);
        c |= maj(r.rattachement_hierarchique(), f.getRattachement_hierarchique(), f::setRattachement_hierarchique);
        c |= maj(r.mission_principale(), f.getMission_principale(), f::setMission_principale);
        c |= maj(r.activites_detaillees(), f.getActivites_detaillees(), f::setActivites_detaillees);
        c |= maj(r.responsabilites(), f.getResponsabilites(), f::setResponsabilites);
        c |= maj(r.competences_techniques(), f.getCompetences_techniques(), f::setCompetences_techniques);
        c |= maj(r.competences_comportementales(), f.getCompetences_comportementales(), f::setCompetences_comportementales);
        c |= maj(r.niveau_etudes(), f.getNiveau_etudes(), f::setNiveau_etudes);
        c |= maj(r.experience_minimale(), f.getExperience_minimale(), f::setExperience_minimale);
        c |= maj(r.certifications(), f.getCertifications(), f::setCertifications);
        c |= maj(r.kpis(), f.getKpis(), f::setKpis);
        c |= maj(r.risques(), f.getRisques(), f::setRisques);
        return c;
    }

    private static boolean maj(String nouveau, String actuel, Consumer<String> setter) {
        if (nouveau == null) {
            return false; // champ non fourni : inchangé
        }
        if (normaliser(nouveau).equals(normaliser(actuel))) {
            return false; // null et "" sont considérés identiques
        }
        setter.accept(nouveau);
        return true;
    }

    private static String normaliser(String s) {
        return s == null ? "" : s.strip();
    }
}
