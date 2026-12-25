package com.bhs.Gestion_FicheDePoste.service.impl;

import com.bhs.Gestion_FicheDePoste.dto.FichePosteSearchCriteria;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.bhs.Gestion_FicheDePoste.entity.Audit.AuditAction;
import com.bhs.Gestion_FicheDePoste.entity.FichePoste;
import com.bhs.Gestion_FicheDePoste.entity.Utilisateur;
import com.bhs.Gestion_FicheDePoste.exception.ForbiddenOperationException;
import com.bhs.Gestion_FicheDePoste.service.AuditService;
import com.bhs.Gestion_FicheDePoste.service.FichePosteExportService;
import com.bhs.Gestion_FicheDePoste.service.FichePosteService;
import com.bhs.Gestion_FicheDePoste.service.UtilisateurService;
import com.bhs.Gestion_FicheDePoste.service.pdf.FichePostePdfGenerator;

@Service
public class FichePosteExportServiceImpl implements FichePosteExportService {
    @Autowired
    private UtilisateurService utilisateurService;

    @Autowired
    private AuditService auditService;

    @Autowired
    private FichePosteService fichePosteService;

    @Autowired
    private FichePostePdfGenerator pdfGenerator;

    // Exportation PDF (fiches sélectionnées)
    @Override
    public byte[] exportSelectedFichesToPdf(List<Integer> ficheIds, Utilisateur user) {
        if (!utilisateurService.hasPermission(user, "EXPORT_PDF")) {
            auditService.logAction(AuditAction.ACCESS_DENIED,
                    "Tentative export PDF sélectionnée(s) par : " + user.getUsername());
            throw new ForbiddenOperationException("Vous n'avez pas le droit d'exporter en PDF");
        }
        List<FichePoste> fiches = new ArrayList<>();
        for (Integer ficheId : ficheIds) {
            fiches.add(fichePosteService.getFicheById(ficheId, user));
        }
        byte[] pdf = pdfGenerator.generer(fiches);
        auditService.logAction(AuditAction.EXPORT_PDF, "Export PDF sélectionnée(s) par : " + user.getUsername());
        return pdf;
    }

    // Exportation PDF (toutes les fiches)
    @Override
    public byte[] exportAllFichesToPdf(Utilisateur user) {
        if (!utilisateurService.hasPermission(user, "EXPORT_PDF")) {
            auditService.logAction(AuditAction.ACCESS_DENIED,
                    "Tentative export PDF (toutes les fiches) par : " + user.getUsername());
            throw new ForbiddenOperationException("Vous n'avez pas le droit d'exporter en PDF");
        }
        byte[] pdf = pdfGenerator.generer(fichePosteService.getAllFiches(user));
        auditService.logAction(AuditAction.EXPORT_PDF, "Export PDF (toutes les fiches) par : " + user.getUsername());
        return pdf;
    }

    // Exportation Excel
    @Override
    public byte[] exportExcel(Utilisateur user) {
        return exportExcel(user, null);
    }

    @Override
    public byte[] exportExcel(Utilisateur user, FichePosteSearchCriteria critere) {
        // Vérification de la permission
        if (!utilisateurService.hasPermission(user, "EXPORT_EXCEL")) {
            auditService.logAction(AuditAction.ACCESS_DENIED, "Tentative export Excel par : " + user.getUsername());
            throw new RuntimeException("Vous n'avez pas le droit d'exporter en Excel");
        }
        List<FichePoste> fiches = critere == null
                ? fichePosteService.getAllFiches(user)
                : fichePosteService.searchFiche(critere, user);
        try (Workbook workbook = new XSSFWorkbook();
                ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Fiches de Poste"); // Feuille Excel
            // Création de la ligne d'en-tête
            Row header = sheet.createRow(0);
            // Style de l'en-tête
            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            font.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(font);
            headerStyle.setFillForegroundColor(IndexedColors.GREEN.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            String[] columns = { // Titre des colonnes
                    "Intitulé de poste", "Direction", "Département", "Service", "Rattachement Hiérarchique",
                    "Mission Principale", "Activités Détaillées", "Responsabilités", "Compétences Techniques",
                    "Compétences Comportementales", "Niveau d'études requis", "Expérience Minimale", "Certifications",
                    "Indicateurs de performance (KPI)", "Risques liés au poste", "Statut", "Version",
                    "Date de création", "Date de mise à jour", "Crée par", "Validé par"
            };
            for (int i = 0; i < columns.length; i++) {
                Cell headerCell = header.createCell(i);
                headerCell.setCellValue(columns[i]);
                headerCell.setCellStyle(headerStyle);
            }
            // Remplissage des lignes
            int rowNum = 1; // Commence après l'en-tête
            for (FichePoste f : fiches) {
                Row row = sheet.createRow(rowNum++);
                // CellStyle rowStyle = (rowNum % 2 == 0) ? evenStyle : oddStyle;
                row.createCell(0).setCellValue(f.getIntitule_poste());
                row.createCell(1).setCellValue(f.getDirection());
                row.createCell(2).setCellValue(f.getDepartement());
                row.createCell(3).setCellValue(f.getService());
                row.createCell(4).setCellValue(f.getRattachement_hierarchique());
                row.createCell(5).setCellValue(f.getMission_principale());
                row.createCell(6).setCellValue(f.getActivites_detaillees());
                row.createCell(7).setCellValue(f.getResponsabilites());
                row.createCell(8).setCellValue(f.getCompetences_techniques());
                row.createCell(9).setCellValue(f.getCompetences_comportementales());
                row.createCell(10).setCellValue(f.getNiveau_etudes());
                row.createCell(11).setCellValue(f.getExperience_minimale());
                row.createCell(12).setCellValue(f.getCertifications());
                row.createCell(13).setCellValue(f.getKpis());
                row.createCell(14).setCellValue(f.getRisques());
                row.createCell(15).setCellValue(f.getStatut());
                row.createCell(16).setCellValue(f.getVersion());
                row.createCell(17).setCellValue(f.getCreated_at());
                row.createCell(18).setCellValue(f.getUpdated_at());
                row.createCell(19).setCellValue(f.getCreateur().getUsername());
                row.createCell(20)
                        .setCellValue(f.getValidateur() != null ? f.getValidateur().getUsername() : "Non validée");
            }
            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }
            sheet.createFreezePane(0, 1);
            workbook.write(baos); // Ecrit le contenu Excel dans le flux mémoire
            workbook.close(); // Fermer
            // Sauvegarder dans l'audit
            auditService.logAction(AuditAction.EXPORT_EXCEL, "Export Excel par : " + user.getUsername());
            return baos.toByteArray(); // Retourne le fichier sous forme de byte array
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de l'export Excel" + e.getMessage()); // Gestion erreur
        }
    }
}