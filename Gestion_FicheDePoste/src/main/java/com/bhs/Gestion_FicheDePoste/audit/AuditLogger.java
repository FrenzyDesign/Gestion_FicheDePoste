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
        log(action, user, null);
    }

    //Journalisation avec détail (utilisée à la connexion, avant toute authentification)
    public void log(AuditAction action, Utilisateur user, String details) {
        Audit audit = new Audit();
        audit.setAction(action);
        audit.setDate_action(LocalDateTime.now());
        audit.setUser(user);
        // La colonne details fait 255 caractères (dictionnaire des données)
        audit.setDetails(details != null && details.length() > 255 ? details.substring(0, 252) + "..." : details);
        auditRepository.save(audit);
    }

    //Nombre d'échecs de connexion d'un utilisateur depuis une date
    public long compterEchecsConnexion(Utilisateur user, LocalDateTime depuis) {
        return auditRepository.countByUserAndActionSince(user.getUser_id(), AuditAction.LOGIN_FAILED, depuis);
    }
}
