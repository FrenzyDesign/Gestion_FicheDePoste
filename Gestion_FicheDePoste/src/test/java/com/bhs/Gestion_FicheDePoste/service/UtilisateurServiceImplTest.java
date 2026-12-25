package com.bhs.Gestion_FicheDePoste.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.bhs.Gestion_FicheDePoste.audit.AuditLogger;
import com.bhs.Gestion_FicheDePoste.entity.Audit.AuditAction;
import com.bhs.Gestion_FicheDePoste.entity.Utilisateur;
import com.bhs.Gestion_FicheDePoste.exception.CompteIndisponibleException;
import com.bhs.Gestion_FicheDePoste.repository.RoleRepository;
import com.bhs.Gestion_FicheDePoste.repository.UtilisateurRepository;
import com.bhs.Gestion_FicheDePoste.service.impl.UtilisateurServiceImpl;

/** Connexion : traçabilité, compte désactivé et blocage après plusieurs échecs. */
@ExtendWith(MockitoExtension.class)
class UtilisateurServiceImplTest {

    @Mock private UtilisateurRepository utilisateurRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuditLogger auditLogger;

    @InjectMocks private UtilisateurServiceImpl service;

    private Utilisateur agent;

    @BeforeEach
    void setUp() {
        agent = new Utilisateur();
        agent.setUser_id(7);
        agent.setUsername("agent");
        agent.setEmail("agent@bhs.sn");
        agent.setPassword("empreinte");
    }

    @Test
    void connexion_reussie_estTracee() {
        when(utilisateurRepository.findByEmail("agent@bhs.sn")).thenReturn(Optional.of(agent));
        when(auditLogger.compterEchecsConnexion(eq(agent), any(LocalDateTime.class))).thenReturn(0L);
        when(passwordEncoder.matches("Secret2026", "empreinte")).thenReturn(true);

        assertTrue(service.authenticate("agent@bhs.sn", "Secret2026").isPresent());
        verify(auditLogger).log(eq(AuditAction.LOGIN_SUCCESS), eq(agent), anyString());
    }

    @Test
    void mauvaisMotDePasse_estRefuse_etTrace() {
        when(utilisateurRepository.findByEmail("agent@bhs.sn")).thenReturn(Optional.of(agent));
        when(auditLogger.compterEchecsConnexion(eq(agent), any(LocalDateTime.class))).thenReturn(1L);
        when(passwordEncoder.matches("faux", "empreinte")).thenReturn(false);

        assertThrows(BadCredentialsException.class, () -> service.authenticate("agent@bhs.sn", "faux"));
        verify(auditLogger).log(eq(AuditAction.LOGIN_FAILED), eq(agent), anyString());
    }

    @Test
    void compteDesactive_neSePeutPlusConnecter() {
        agent.setActif(false);
        when(utilisateurRepository.findByEmail("agent@bhs.sn")).thenReturn(Optional.of(agent));

        assertThrows(CompteIndisponibleException.class, () -> service.authenticate("agent@bhs.sn", "Secret2026"));
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    void cinqEchecsRecents_bloquentLeCompte_memeAvecLeBonMotDePasse() {
        when(utilisateurRepository.findByEmail("agent@bhs.sn")).thenReturn(Optional.of(agent));
        when(auditLogger.compterEchecsConnexion(eq(agent), any(LocalDateTime.class))).thenReturn(5L);

        assertThrows(CompteIndisponibleException.class, () -> service.authenticate("agent@bhs.sn", "Secret2026"));
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    void adresseInconnue_estRefusee_etTracee() {
        when(utilisateurRepository.findByEmail("inconnu@bhs.sn")).thenReturn(Optional.empty());

        assertThrows(BadCredentialsException.class, () -> service.authenticate("inconnu@bhs.sn", "x"));
        verify(auditLogger).log(eq(AuditAction.LOGIN_FAILED), eq((Utilisateur) null), anyString());
    }

    @Test
    void unNouveauCompteEstActifParDefaut() {
        assertTrue(new Utilisateur().isActif());
        agent.setActif(false);
        assertFalse(agent.isActif());
    }
}
