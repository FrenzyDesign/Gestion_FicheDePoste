package com.bhs.Gestion_FicheDePoste.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.bhs.Gestion_FicheDePoste.dto.AuditDTO;
import com.bhs.Gestion_FicheDePoste.entity.Audit;
import com.bhs.Gestion_FicheDePoste.entity.FichePoste;
import com.bhs.Gestion_FicheDePoste.entity.Audit.AuditAction;
import com.bhs.Gestion_FicheDePoste.exception.BusinessRuleException;
import com.bhs.Gestion_FicheDePoste.repository.AuditRepository;
import com.bhs.Gestion_FicheDePoste.service.AuditService;
import com.bhs.Gestion_FicheDePoste.service.UtilisateurService;

@Service
public class AuditServiceImpl implements AuditService{
    @Autowired
    public AuditRepository auditRepository;

    @Autowired
    public UtilisateurService utilisateurService;

    @Override
    @Transactional(readOnly = true)
    public List<Audit> getAllLogs(){
        return auditRepository.findAll(Sort.by(Sort.Direction.DESC, "dateAction"));
    }
    @Override
    @Transactional(readOnly = true)
    public List<Audit> getLogsByUser(Integer id){ return auditRepository.findByUserId(id); }

    @Override
    @Transactional(readOnly = true)
    public List<Audit> getLogsByFiche(Integer ficheId){ return auditRepository.findByFicheId(ficheId); }

    @Override
    @Transactional(readOnly = true)
    public List<Audit> getLogsByAction(String action){
        // valueOf lève IllegalArgumentException si l'action n'existe pas -> HTTP 400
        return auditRepository.findByActionOrderByDateActionDesc(AuditAction.valueOf(action));
    }
    @Override
    @Transactional(readOnly = true)
    public List<Audit> getLogsByDateRange(LocalDateTime start, LocalDateTime end){
        if(start.isAfter(end)){
            throw new BusinessRuleException("La date de début doit précéder la date de fin.");
        }
        return auditRepository.findByDateActionBetweenOrderByDateActionDesc(start, end);
    }
    @Override
    public void logAction (AuditAction action, FichePoste fiche, String details) {
        Audit audit = new Audit();
        audit.setAction(action);
        audit.setDate_action(LocalDateTime.now());
        audit.setUser(utilisateurService.getCurrentUser());
        audit.setFiche(fiche);
        audit.setFiche_version(fiche.getVersion());
        audit.setDetails(tronquer(details));
        auditRepository.save(audit);
    }
    @Override
    public void logAction (AuditAction action, String details) {
        Audit audit = new Audit();
        audit.setAction(action);
        audit.setDate_action(LocalDateTime.now());
        audit.setUser(utilisateurService.getCurrentUser());
        audit.setDetails(tronquer(details));
        auditRepository.save(audit);
    }
    /** La colonne details fait 255 caractères : on tronque pour ne jamais faire échouer la journalisation. */
    private static String tronquer(String details) {
        if (details == null || details.length() <= 255) {
            return details;
        }
        return details.substring(0, 252) + "...";
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logAccessDenied (String details) {
        logAction(AuditAction.ACCESS_DENIED, details);
    }
    @Override
    public AuditDTO toDto(Audit audit) {
        AuditDTO dto = new AuditDTO();
        dto.setAuditId(audit.getAudit_id());
        dto.setAction(audit.getAction() != null ? audit.getAction().name() : null);
        dto.setDateAction(audit.getDate_action());
        dto.setDetails(audit.getDetails());
        if (audit.getUser() != null) {
            dto.setUserNom(audit.getUser().getUsername());
            dto.setUserRole(audit.getUser().getRoles().isEmpty() ? ""
                : audit.getUser().getRoles().get(0).getRole_name());
        }
        if (audit.getFiche() != null) {
            dto.setFicheId(audit.getFiche().getFiche_id());
            dto.setFicheVersion(audit.getFiche_version());
        }
        return dto;
    }
}