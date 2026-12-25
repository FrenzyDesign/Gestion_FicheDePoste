package com.bhs.Gestion_FicheDePoste.service;

import java.time.LocalDateTime;
import java.util.List;
import com.bhs.Gestion_FicheDePoste.dto.AuditDTO;
import com.bhs.Gestion_FicheDePoste.entity.Audit;
import com.bhs.Gestion_FicheDePoste.entity.Audit.AuditAction;
import com.bhs.Gestion_FicheDePoste.entity.FichePoste;

public interface AuditService {
    List<Audit> getAllLogs();
    List<Audit> getLogsByUser(Integer id);
    List<Audit> getLogsByFiche(Integer ficheId);
    List<Audit> getLogsByAction(String action);
    List<Audit> getLogsByDateRange(LocalDateTime start, LocalDateTime end);
    void logAction (AuditAction action, FichePoste fiche, String details);
    void logAction (AuditAction action, String details);
    void logAccessDenied (String details);
    AuditDTO toDto(Audit audit);
}