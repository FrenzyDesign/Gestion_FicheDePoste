package com.bhs.Gestion_FicheDePoste.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bhs.Gestion_FicheDePoste.dto.FichePosteDTO;
import com.bhs.Gestion_FicheDePoste.dto.FichePosteRequest;
import com.bhs.Gestion_FicheDePoste.dto.FichePosteSearchCriteria;
import com.bhs.Gestion_FicheDePoste.dto.PageResponse;
import com.bhs.Gestion_FicheDePoste.dto.RefusRequest;
import com.bhs.Gestion_FicheDePoste.dto.VersionComparisonDTO;
import com.bhs.Gestion_FicheDePoste.dto.VersionHistoriqueDTO;
import com.bhs.Gestion_FicheDePoste.entity.Utilisateur;
import com.bhs.Gestion_FicheDePoste.mapper.FichePosteMapper;
import com.bhs.Gestion_FicheDePoste.service.FichePosteService;
import com.bhs.Gestion_FicheDePoste.service.FichePosteVersionService;
import com.bhs.Gestion_FicheDePoste.service.UtilisateurService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/fiches")
@Tag(name = "Fiches de poste", description = "Cycle de vie, recherche et versions des fiches de poste")
@SecurityRequirement(name = "bearerAuth")
public class FichePosteController {

    private final FichePosteService fichePosteService;
    private final FichePosteVersionService versionService;
    private final UtilisateurService utilisateurService;
    private final FichePosteMapper mapper;

    public FichePosteController(FichePosteService fichePosteService,
                                FichePosteVersionService versionService,
                                UtilisateurService utilisateurService,
                                FichePosteMapper mapper) {
        this.fichePosteService = fichePosteService;
        this.versionService = versionService;
        this.utilisateurService = utilisateurService;
        this.mapper = mapper;
    }

    // ---------- Cycle de vie ----------

    @Operation(summary = "Créer une fiche (statut Brouillon, version 1)")
    @PreAuthorize("hasAuthority('CREATE_FICHE')")
    @PostMapping
    public ResponseEntity<FichePosteDTO> createFiche(@Valid @RequestBody FichePosteRequest request) {
        Utilisateur user = utilisateurService.getCurrentUser();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(mapper.toDto(fichePosteService.create(request, user)));
    }

    @Operation(summary = "Modifier une fiche (crée une nouvelle version ; motif obligatoire si la fiche est validée)")
    @PreAuthorize("hasAuthority('EDIT_FICHE')")
    @PutMapping("/{id}")
    public ResponseEntity<FichePosteDTO> updateFiche(@PathVariable Integer id,
                                                     @Valid @RequestBody FichePosteRequest request,
                                                     @RequestParam(name = "version", required = false) Integer versionAttendue) {
        Utilisateur user = utilisateurService.getCurrentUser();
        return ResponseEntity.ok(mapper.toDto(fichePosteService.update(id, request, user, versionAttendue)));
    }

    @Operation(summary = "Soumettre une fiche (RH) : Brouillon -> Soumise")
    @PreAuthorize("hasAuthority('SUBMIT_FICHE')")
    @PutMapping("/{id}/submit")
    public ResponseEntity<FichePosteDTO> submitFiche(@PathVariable Integer id) {
        Utilisateur user = utilisateurService.getCurrentUser();
        return ResponseEntity.ok(mapper.toDto(fichePosteService.soumettreFiche(id, user)));
    }

    @Operation(summary = "Valider une fiche (manager) : Soumise -> En validation")
    @PreAuthorize("hasAuthority('VALIDATE_FICHE')")
    @PutMapping("/{id}/validate")
    public ResponseEntity<FichePosteDTO> validateFiche(@PathVariable Integer id) {
        Utilisateur user = utilisateurService.getCurrentUser();
        return ResponseEntity.ok(mapper.toDto(fichePosteService.validatedFiche(id, user)));
    }

    @Operation(summary = "Approuver une fiche (Direction CH) : En validation -> Validée")
    @PreAuthorize("hasAuthority('APPROVE_FICHE')")
    @PutMapping("/{id}/approve")
    public ResponseEntity<FichePosteDTO> approveFiche(@PathVariable Integer id) {
        Utilisateur user = utilisateurService.getCurrentUser();
        return ResponseEntity.ok(mapper.toDto(fichePosteService.approvedFiche(id, user)));
    }

    @Operation(summary = "Refuser une fiche avec motif : elle passe en Refusée")
    @PreAuthorize("hasAuthority('REJECT_FICHE')")
    @PutMapping("/{id}/reject")
    public ResponseEntity<FichePosteDTO> rejectFiche(@PathVariable Integer id,
                                                     @Valid @RequestBody RefusRequest request) {
        Utilisateur user = utilisateurService.getCurrentUser();
        return ResponseEntity.ok(mapper.toDto(fichePosteService.refuserFiche(id, request.motif(), user)));
    }

    @Operation(summary = "Archiver une fiche validée")
    @PreAuthorize("hasAuthority('ARCHIVE_FICHE')")
    @PutMapping("/{id}/archive")
    public ResponseEntity<FichePosteDTO> archiveFiche(@PathVariable Integer id) {
        Utilisateur user = utilisateurService.getCurrentUser();
        return ResponseEntity.ok(mapper.toDto(fichePosteService.archiverFiche(id, user)));
    }

    @Operation(summary = "Supprimer (logiquement) une fiche en brouillon")
    @PreAuthorize("hasAuthority('EDIT_FICHE')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFiche(@PathVariable Integer id) {
        Utilisateur user = utilisateurService.getCurrentUser();
        fichePosteService.deleteFiche(id, user);
        return ResponseEntity.noContent().build();
    }

    // ---------- Consultation et recherche ----------

    @Operation(summary = "Consulter une fiche")
    @PreAuthorize("hasAuthority('VIEW_FICHE') or hasAuthority('READ_ONLY')")
    @GetMapping("/{id}")
    public ResponseEntity<FichePosteDTO> consulterFiche(@PathVariable Integer id) {
        Utilisateur user = utilisateurService.getCurrentUser();
        return ResponseEntity.ok(mapper.toDto(fichePosteService.consulterFiche(id, user)));
    }

    @Operation(summary = "Lister toutes les fiches")
    @PreAuthorize("hasAuthority('VIEW_FICHE') or hasAuthority('READ_ONLY')")
    @GetMapping
    public ResponseEntity<List<FichePosteDTO>> getAllFiches() {
        Utilisateur user = utilisateurService.getCurrentUser();
        return ResponseEntity.ok(mapper.toDtoList(fichePosteService.getAllFiches(user)));
    }

    @Operation(summary = "Rechercher des fiches (liste complète)")
    @PreAuthorize("hasAuthority('SEARCH_FICHE')")
    @PostMapping("/search")
    public ResponseEntity<List<FichePosteDTO>> searchFiches(
            @RequestBody(required = false) FichePosteSearchCriteria critere) {
        Utilisateur user = utilisateurService.getCurrentUser();
        return ResponseEntity.ok(mapper.toDtoList(fichePosteService.searchFiche(critere, user)));
    }

    @Operation(summary = "Rechercher des fiches avec pagination (?page=0&size=10&sort=intitulePoste,asc)")
    @PreAuthorize("hasAuthority('SEARCH_FICHE')")
    @PostMapping("/search/page")
    public ResponseEntity<PageResponse<FichePosteDTO>> searchFichesPage(
            @RequestBody(required = false) FichePosteSearchCriteria critere,
            @PageableDefault(size = 10, sort = "fiche_id") Pageable pageable) {
        Utilisateur user = utilisateurService.getCurrentUser();
        Page<FichePosteDTO> page = fichePosteService.searchFichePage(critere, pageable, user).map(mapper::toDto);
        return ResponseEntity.ok(PageResponse.from(page));
    }

    // ---------- Versions ----------

    @Operation(summary = "Historique des versions d'une fiche (contenu intégral de chaque version)")
    @PreAuthorize("hasAuthority('VIEW_VERSIONS')")
    @GetMapping("/{id}/versions")
    public ResponseEntity<List<VersionHistoriqueDTO>> getVersions(@PathVariable Integer id) {
        return ResponseEntity.ok(versionService.listerVersions(id));
    }

    @Operation(summary = "Comparer deux versions d'une fiche (?v1=1&v2=3)")
    @PreAuthorize("hasAuthority('VIEW_VERSIONS')")
    @GetMapping("/{id}/versions/compare")
    public ResponseEntity<VersionComparisonDTO> comparerVersions(@PathVariable Integer id,
                                                                 @RequestParam Integer v1,
                                                                 @RequestParam Integer v2) {
        return ResponseEntity.ok(versionService.comparer(id, v1, v2));
    }

    @Operation(summary = "Consulter une version précise d'une fiche")
    @PreAuthorize("hasAuthority('VIEW_VERSIONS')")
    @GetMapping("/{id}/versions/{numero}")
    public ResponseEntity<VersionHistoriqueDTO> getVersion(@PathVariable Integer id,
                                                           @PathVariable Integer numero) {
        return ResponseEntity.ok(versionService.getVersion(id, numero));
    }
}
