export type StatusFiche = 'Brouillon' | 'Soumise' | 'Refusée' | 'En validation' | 'Validée' | 'Archivée';

export type RoleApp = 'RH' | 'MANAGER' | 'DCH' | 'AGENT' | 'AUDIT' | 'ADMIN';

export const ROLE_LABELS: Record<RoleApp, string> = {
    'RH': 'Responsable RH',
    'MANAGER': 'Manager',
    'DCH': 'Direction CH',
    'AGENT': 'Agent',
    'AUDIT': 'Audit',
    'ADMIN': 'Administrateur',
};

export type Permission =
    | 'CREATE_FICHE'
    | 'EDIT_FICHE'
    | 'SUBMIT_FICHE'
    | 'ARCHIVE_FICHE'
    | 'VALIDATE_FICHE'
    | 'APPROVE_FICHE'
    | 'REJECT_FICHE'
    | 'VIEW_FICHE'
    | 'SEARCH_FICHE'
    | 'EXPORT_PDF'
    | 'EXPORT_EXCEL'
    | 'READ_ONLY'
    | 'VIEW_HISTORY'
    | 'VIEW_VERSIONS'
    | 'MANAGE_USERS'
    | 'ASSIGN_ROLE';

export const PERMISSIONS_BY_ROLE: Record<RoleApp, Permission[]> = {
    'RH': [
        'CREATE_FICHE',
        'EDIT_FICHE',
        'SUBMIT_FICHE',
        'ARCHIVE_FICHE',
        'VIEW_FICHE',
        'VIEW_VERSIONS',
        'SEARCH_FICHE',
        'EXPORT_PDF',
        'EXPORT_EXCEL',
    ],
    'MANAGER': [
        'VALIDATE_FICHE',
        'REJECT_FICHE',
        'VIEW_FICHE',
        'VIEW_VERSIONS',
        'SEARCH_FICHE',
        'EXPORT_PDF',
    ],
    'DCH': [
        'APPROVE_FICHE',
        'REJECT_FICHE',
        'VIEW_FICHE',
        'VIEW_VERSIONS',
        'SEARCH_FICHE',
        'EXPORT_PDF',
    ],
    'AGENT': [
        'SEARCH_FICHE',
        'READ_ONLY',
    ],
    'AUDIT': [  
        'READ_ONLY',
        'VIEW_HISTORY',
        'VIEW_VERSIONS',
        'SEARCH_FICHE',
    ],
    'ADMIN': [
        'MANAGE_USERS',
        'ASSIGN_ROLE',
    ],
}

export interface FichePoste {
    fiche_id: number;
    intitule_poste: string;
    direction: string;
    departement: string;
    service: string;
    rattachement_hierarchique: string;
    mission_principale: string;
    activites_detaillees: string;
    responsabilites: string;
    competences_techniques: string;
    competences_comportementales: string;
    niveau_etudes: string;
    experience_minimale: string;
    certifications: string;
    kpis: string;
    risques: string;
    statut: StatusFiche;
    version: number;
    motif_refus?: string | null;
    created_at: string;
    updated_at: string;
    createurNom?: string;
    validateurNom?: string;
    approbateurNom?: string;
    createurId?: number;
    validateurId?: number;
}

export interface AuditEntry {
    auditId: number;
    action: string;
    dateAction: string;
    details: string;
    userNom: string;
    userRole: string;
    ficheId?: number;
    ficheVersion?: number;
}

export interface FicheSearchCriteria{
    intitulePoste?: string;
    direction?: string;
    departement?: string;
    statut?: string;
    competencesTechniques?: string;
    competencesComportementales?: string;
}

//Une version (instantané complet) d'une fiche
export interface FicheVersion {
    version_id: number;
    fiche_id: number;
    numero_version: number;
    intitule_poste: string;
    direction: string;
    departement: string;
    service: string;
    rattachement_hierarchique: string;
    mission_principale: string;
    activites_detaillees: string;
    responsabilites: string;
    competences_techniques: string;
    competences_comportementales: string;
    niveau_etudes: string;
    experience_minimale: string;
    certifications: string;
    kpis: string;
    risques: string;
    auteurNom: string | null;
    date_version: string;
    motif_modification: string | null;
    statut_avant: string | null;
}

//Une version + les événements du workflow survenus sur cette version
export interface VersionHistorique {
    version: FicheVersion;
    evenements: AuditEntry[];
}

export interface ChampDiff {
    champ: string;
    libelle: string;
    avant: string | null;
    apres: string | null;
    modifie: boolean;
}

export interface VersionComparison {
    ficheId: number;
    versionAvant: number;
    versionApres: number;
    nbChampsModifies: number;
    champs: ChampDiff[];
}
