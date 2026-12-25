package com.bhs.Gestion_FicheDePoste.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.bhs.Gestion_FicheDePoste.dto.AuditDTO;
import com.bhs.Gestion_FicheDePoste.entity.Audit;
import com.bhs.Gestion_FicheDePoste.service.AuditService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/audit")
@PreAuthorize("hasAuthority('VIEW_HISTORY')")
@Tag(name = "Audit", description = "Journal des actions (lecture seule)")
@SecurityRequirement(name = "bearerAuth")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) { this.auditService = auditService; }

    @GetMapping
    public ResponseEntity<List<AuditDTO>> getAllAudits() {
        return ResponseEntity.ok(convertir(auditService.getAllLogs()));
    }
    @GetMapping("/fiche/{ficheId}")
    public ResponseEntity<List<AuditDTO>> getAuditByFiche(@PathVariable Integer ficheId) {
        return ResponseEntity.ok(convertir(auditService.getLogsByFiche(ficheId)));
    }
    @GetMapping("/utilisateur/{userId}")
    public ResponseEntity<List<AuditDTO>> getAuditByUser(@PathVariable Integer userId) {
        return ResponseEntity.ok(convertir(auditService.getLogsByUser(userId)));
    }
    @GetMapping("/action/{action}")
    public ResponseEntity<List<AuditDTO>> getAuditByAction(@PathVariable String action) {
        return ResponseEntity.ok(convertir(auditService.getLogsByAction(action)));
    }
    @GetMapping("/period")
    public ResponseEntity<List<AuditDTO>> getAuditByDateRange(@RequestParam LocalDateTime startDate,
                                                              @RequestParam LocalDateTime endDate) {
        return ResponseEntity.ok(convertir(auditService.getLogsByDateRange(startDate, endDate)));
    }

    private List<AuditDTO> convertir(List<Audit> logs) {
        return logs.stream().map(auditService::toDto).toList();
    }
}