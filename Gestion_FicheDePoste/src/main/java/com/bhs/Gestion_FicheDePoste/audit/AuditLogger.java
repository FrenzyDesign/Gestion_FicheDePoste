package com.bhs.Gestion_FicheDePoste.audit;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.bhs.Gestion_FicheDePoste.entity.Audit;
import com.bhs.Gestion_FicheDePoste.entity.Utilisateur;
import com.bhs.Gestion_FicheDePoste.entity.Audit.AuditAction;
import com.bhs.Gestion_FicheDePoste.repository.AuditRepository;

@Component
public class AuditLogger {
    
    @Autowired
    private AuditRepository auditRepository;

    //Journalisation générique
    public void log(AuditAction action, Utilisateur user) {
        Audit audit = new Audit();
        audit.setAction(action);
        audit.setDate_action(LocalDateTime.now());
        audit.setUser(user);
        auditRepository.save(audit);
    }
}
