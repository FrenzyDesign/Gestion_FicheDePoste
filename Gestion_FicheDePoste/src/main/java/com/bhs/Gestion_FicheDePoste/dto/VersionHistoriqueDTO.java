package com.bhs.Gestion_FicheDePoste.dto;

import java.util.List;

public record VersionHistoriqueDTO(FichePosteVersionDTO version, List<AuditDTO> evenements) {
}
