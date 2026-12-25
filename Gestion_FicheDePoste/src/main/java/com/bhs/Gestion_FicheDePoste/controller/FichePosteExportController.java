package com.bhs.Gestion_FicheDePoste.controller;

import com.bhs.Gestion_FicheDePoste.dto.FichePosteSearchCriteria;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bhs.Gestion_FicheDePoste.entity.Utilisateur;
import com.bhs.Gestion_FicheDePoste.service.FichePosteExportService;
import com.bhs.Gestion_FicheDePoste.service.UtilisateurService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


@RestController
@RequestMapping("/api/export")
public class FichePosteExportController {

    @Autowired
    private FichePosteExportService fichePosteExportService;

    @Autowired
    private UtilisateurService utilisateurService;

    //Export PDF (Fiches sélectionnées)
    @PreAuthorize("hasAuthority('EXPORT_PDF')")
    @PostMapping("/fiche/pdf/selected")
    public ResponseEntity<byte[]> exportSelectedFichesToPDF(@RequestBody List<Integer> ids) {
        //Récuperer l'utilisateur connecté
        Utilisateur user = utilisateurService.getCurrentUser();
        //Vérification des rôles
        if(!utilisateurService.hasPermission(user, "EXPORT_PDF")){
            return ResponseEntity.status(403).build();
        }
        byte[] pdf = fichePosteExportService.exportSelectedFichesToPdf(ids, user);
        return ResponseEntity.ok()
        .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=fiches_selectionnes.pdf")
        .contentType(org.springframework.http.MediaType.APPLICATION_PDF)
        .body(pdf);
    }
    //Export PDF (Toutes les fiches)
    @PreAuthorize("hasAuthority('EXPORT_PDF')")
    @GetMapping("/fiche/pdf/all")
    public ResponseEntity<byte[]> exportAllFichesToPDF() {
        //Récuperer l'utilisateur connecté
        Utilisateur user = utilisateurService.getCurrentUser();
        //Vérification des rôles
        if(!utilisateurService.hasPermission(user, "EXPORT_PDF")){
            return ResponseEntity.status(403).build();
        }
        byte[] pdf = fichePosteExportService.exportAllFichesToPdf(user);
        return ResponseEntity.ok()
        .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=toutes_les_fiches.pdf")
        .contentType(org.springframework.http.MediaType.APPLICATION_PDF)
        .body(pdf);
    }
    //Export Excel
    @PreAuthorize("hasAuthority('EXPORT_EXCEL')")
    @GetMapping("/fiche/excel")
    public ResponseEntity<org.springframework.core.io.Resource> exportExcel() {
        //Récuperer l'utilisateur connecté
        Utilisateur user = utilisateurService.getCurrentUser();
        //Vérification des rôles
        if(!utilisateurService.hasPermission(user, "EXPORT_EXCEL")){
            return ResponseEntity.status(403).build();
        }
        byte[] excel = fichePosteExportService.exportExcel(user);
        ByteArrayResource resource = new ByteArrayResource(excel);
        return ResponseEntity.ok()
            .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=fiches.xlsx")
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .contentLength(excel.length)
            .body(resource);
    }

    //Export Excel des fiches correspondant aux critères de recherche (ex. : seulement les fiches validées)
    @PreAuthorize("hasAuthority('EXPORT_EXCEL')")
    @PostMapping("/fiche/excel/search")
    public ResponseEntity<org.springframework.core.io.Resource> exportExcelFiltre(
            @RequestBody(required = false) FichePosteSearchCriteria critere) {
        Utilisateur user = utilisateurService.getCurrentUser();
        byte[] excel = fichePosteExportService.exportExcel(user, critere);
        ByteArrayResource resource = new ByteArrayResource(excel);
        return ResponseEntity.ok()
            .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=fiches.xlsx")
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .contentLength(excel.length)
            .body(resource);
    }
}
