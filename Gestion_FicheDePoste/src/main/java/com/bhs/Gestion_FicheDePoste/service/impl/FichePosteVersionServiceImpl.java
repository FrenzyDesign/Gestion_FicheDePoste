package com.bhs.Gestion_FicheDePoste.service.impl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bhs.Gestion_FicheDePoste.dto.AuditDTO;
import com.bhs.Gestion_FicheDePoste.dto.ChampDiffDTO;
import com.bhs.Gestion_FicheDePoste.dto.VersionComparisonDTO;
import com.bhs.Gestion_FicheDePoste.dto.VersionHistoriqueDTO;
import com.bhs.Gestion_FicheDePoste.entity.Audit;
import com.bhs.Gestion_FicheDePoste.entity.FichePoste;
import com.bhs.Gestion_FicheDePoste.entity.FichePosteVersion;
import com.bhs.Gestion_FicheDePoste.entity.StatutFiche;
import com.bhs.Gestion_FicheDePoste.entity.Utilisateur;
import com.bhs.Gestion_FicheDePoste.exception.ResourceNotFoundException;
import com.bhs.Gestion_FicheDePoste.mapper.FichePosteMapper;
import com.bhs.Gestion_FicheDePoste.repository.AuditRepository;
import com.bhs.Gestion_FicheDePoste.repository.FichePosteRepository;
import com.bhs.Gestion_FicheDePoste.repository.FichePosteVersionRepository;
import com.bhs.Gestion_FicheDePoste.service.AuditService;
import com.bhs.Gestion_FicheDePoste.service.FichePosteVersionService;

@Service
@Transactional
public class FichePosteVersionServiceImpl implements FichePosteVersionService {

    private static final Map<String, String> LIBELLES = new LinkedHashMap<>();
    static {
        LIBELLES.put("intitule_poste", "Intitulé du poste");
        LIBELLES.put("direction", "Direction");
        LIBELLES.put("departement", "Département");
        LIBELLES.put("service", "Service");
        LIBELLES.put("rattachement_hierarchique", "Rattachement hiérarchique");
        LIBELLES.put("mission_principale", "Mission principale");
        LIBELLES.put("activites_detaillees", "Activités détaillées");
        LIBELLES.put("responsabilites", "Responsabilités");
        LIBELLES.put("competences_techniques", "Compétences techniques");
        LIBELLES.put("competences_comportementales", "Compétences comportementales");
        LIBELLES.put("niveau_etudes", "Niveau d'études");
        LIBELLES.put("experience_minimale", "Expérience minimale");
        LIBELLES.put("certifications", "Certifications");
        LIBELLES.put("kpis", "Indicateurs de performance (KPI)");
        LIBELLES.put("risques", "Risques liés au poste");
    }

    private final FichePosteVersionRepository versionRepository;
    private final FichePosteRepository fichePosteRepository;
    private final AuditRepository auditRepository;
    private final AuditService auditService;
    private final FichePosteMapper mapper;

    public FichePosteVersionServiceImpl(FichePosteVersionRepository versionRepository,
                                        FichePosteRepository fichePosteRepository,
                                        AuditRepository auditRepository,
                                        AuditService auditService,
                                        FichePosteMapper mapper) {
        this.versionRepository = versionRepository;
        this.fichePosteRepository = fichePosteRepository;
        this.auditRepository = auditRepository;
        this.auditService = auditService;
        this.mapper = mapper;
    }

    @Override
    public FichePosteVersion enregistrerVersion(FichePoste fiche, Utilisateur auteur, String motif,
                                                StatutFiche statutAvant) {
        return versionRepository.save(FichePosteVersion.snapshotOf(fiche, auteur, motif, statutAvant));
    }

    @Override
    @Transactional(readOnly = true)
    public List<VersionHistoriqueDTO> listerVersions(Integer ficheId) {
        verifierFiche(ficheId);
        Map<Integer, List<AuditDTO>> evenements = evenementsParVersion(ficheId);
        return versionRepository.findAllByFicheId(ficheId).stream()
                .map(v -> new VersionHistoriqueDTO(mapper.toDto(v),
                        evenements.getOrDefault(v.getNumero_version(), List.of())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public VersionHistoriqueDTO getVersion(Integer ficheId, Integer numero) {
        FichePosteVersion v = trouver(ficheId, numero);
        return new VersionHistoriqueDTO(mapper.toDto(v),
                evenementsParVersion(ficheId).getOrDefault(numero, List.of()));
    }

    @Override
    @Transactional(readOnly = true)
    public VersionComparisonDTO comparer(Integer ficheId, Integer versionAvant, Integer versionApres) {
        Map<String, String> avant = trouver(ficheId, versionAvant).contenu();
        Map<String, String> apres = trouver(ficheId, versionApres).contenu();
        List<ChampDiffDTO> champs = new ArrayList<>();
        int nbModifies = 0;
        for (Map.Entry<String, String> e : LIBELLES.entrySet()) {
            String a = normaliser(avant.get(e.getKey()));
            String b = normaliser(apres.get(e.getKey()));
            boolean modifie = !a.equals(b);
            if (modifie) nbModifies++;
            champs.add(new ChampDiffDTO(e.getKey(), e.getValue(), a, b, modifie));
        }
        return new VersionComparisonDTO(ficheId, versionAvant, versionApres, nbModifies, champs);
    }

    private void verifierFiche(Integer ficheId) {
        if (!fichePosteRepository.existsById(ficheId)) {
            throw new ResourceNotFoundException("Fiche introuvable : " + ficheId);
        }
    }

    private FichePosteVersion trouver(Integer ficheId, Integer numero) {
        return versionRepository.findByFicheIdAndNumero(ficheId, numero)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Version " + numero + " introuvable pour la fiche " + ficheId));
    }

    private Map<Integer, List<AuditDTO>> evenementsParVersion(Integer ficheId) {
        return auditRepository.findByFicheId(ficheId).stream()
                .filter(a -> a.getFiche_version() != null)
                .sorted(Comparator.comparing(Audit::getDate_action))
                .collect(Collectors.groupingBy(Audit::getFiche_version,
                        Collectors.mapping(auditService::toDto, Collectors.toList())));
    }

    private static String normaliser(String s) { return s == null ? "" : s.strip(); }
}