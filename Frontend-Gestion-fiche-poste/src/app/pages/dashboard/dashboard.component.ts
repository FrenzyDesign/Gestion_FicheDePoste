import { CommonModule, NgClass } from "@angular/common";
import { HttpErrorResponse } from "@angular/common/http";
import { Observable } from "rxjs";
import { Component, HostListener, OnInit, ViewEncapsulation } from "@angular/core";
import { AuditEntry, ChampDiff, FicheVersion, FichePoste, Permission, PERMISSIONS_BY_ROLE, ROLE_LABELS, RoleApp, VersionComparison, VersionHistorique } from "../../models/fiche.model";
import { AbstractControl, FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from "@angular/forms";
import { AuthResponse, AuthService } from "../../services/auth.service";
import { FicheService } from "../../services/fiche.service";
import { AuditService } from "../../services/audit.service";
import { Utilisateur, UtilisateurService } from "../../services/utilisateur.service";
import { Router } from "@angular/router";

//Interfaces locales
interface MenuItem {
    id: string;
    label: string;
    icon: string;
    permission: Permission;
    bottom?: boolean;
}

interface ConfirmationConfig {
    visible: boolean;
    titre: string;
    message: string;
    details: string;
    labelOk: string;
    type: 'danger' | 'warning' | 'success';
    action: () => void;
}       

const CONFIRMATION_VIDE: ConfirmationConfig = {
    visible: false,
    titre: '',
    message: '',
    details: '',
    labelOk: 'Confirmer',
    type: 'danger',
    action: () => {}
};


//Les items de menu possibles
const ALL_MENU_ITEMS: MenuItem[] = [
    {id: 'creer', label: 'Créer une fiche', icon: 'pencil', permission: 'CREATE_FICHE'},
    {id: 'modifier', label: 'Modifier une fiche', icon: 'modify', permission: 'EDIT_FICHE'},
    {id: 'soumettre', label: 'Soumettre', icon: 'validation', permission: 'SUBMIT_FICHE'},
    {id: 'archiver', label: 'Archiver', icon: 'file-storage', permission: 'ARCHIVE_FICHE'},
    {id: 'valider', label: 'Valider', icon: 'validation', permission: 'VALIDATE_FICHE'},
    {id: 'approuver', label: 'Approuver', icon: 'approve', permission: 'APPROVE_FICHE'},
    {id: 'historique', label: 'Historique', icon: 'historical', permission: 'VIEW_HISTORY'},
    {id: 'consulter', label: 'Consulter', icon: 'view', permission: 'VIEW_HISTORY'},
    {id: 'version', label: 'Version', icon: 'version', permission: 'VIEW_VERSIONS'},
    {id: 'rechercher', label: 'Rechercher', icon: 'search', permission: 'SEARCH_FICHE'},
    {id: 'exporter', label: 'Exporter', icon: 'export-file', permission: 'EXPORT_PDF'},
    {id: 'creer-user', label: 'Créer utilisateur', icon: 'add-user', permission: 'MANAGE_USERS'},
    {id: 'modifier-user', label: 'Modifier utilisateur', icon: 'modify-user', permission: 'MANAGE_USERS'},
    {id: 'password-user', label: 'Mot de passe', icon: 'password', permission: 'MANAGE_USERS'},
    {id: 'supprimer', label: 'Désactiver / réactiver', icon: 'delete-user', permission: 'MANAGE_USERS'},
    {id: 'assigner', label: 'Assigner un rôle', icon: 'assigner', permission: 'ASSIGN_ROLE'},
    {id: 'retirer-role', label: 'Retirer un rôle', icon: 'deassigner', permission: 'ASSIGN_ROLE'},
    {id: 'selectionner', label: 'Sélectionner', icon: 'check', permission: 'VIEW_FICHE', bottom: true},
];

//Nombre de fiches par page
const PAGE_SIZE = 12;

//Champs d'une version, dans l'ordre d'affichage
const CHAMPS_VERSION: [string, string][] = [
    ['intitule_poste', 'Intitulé du poste'],
    ['direction', 'Direction'],
    ['departement', 'Département'],
    ['service', 'Service'],
    ['rattachement_hierarchique', 'Rattachement hiérarchique'],
    ['mission_principale', 'Mission principale'],
    ['activites_detaillees', 'Activités détaillées'],
    ['responsabilites', 'Responsabilités'],
    ['competences_techniques', 'Compétences techniques'],
    ['competences_comportementales', 'Compétences comportementales'],
    ['niveau_etudes', "Niveau d'études requis"],
    ['experience_minimale', 'Expérience minimale'],
    ['certifications', 'Certifications'],
    ['kpis', 'Indicateurs de performance (KPI)'],
    ['risques', 'Risques liés au poste'],
];


//Mot de passe : au moins une lettre et un chiffre (8 caractères minimum, vérifiés aussi par le serveur)
const MOT_DE_PASSE_ROBUSTE = /^(?=.*[A-Za-z])(?=.*\d).+$/;

@Component({
    selector: 'app-dashboard',
    standalone: true,
    encapsulation: ViewEncapsulation.None,
    imports: [CommonModule, FormsModule, ReactiveFormsModule],
    templateUrl: './dashboard.component.html',
    styleUrls: ['dashboard.component.css']
})
export class DashboardComponent implements OnInit{
    //Utilisateur et Rôle
    currentUser!: AuthResponse;
    activeRole!: RoleApp;
    activeRolePermissions: Permission[] = [];
    //Droits réels renvoyés par le serveur (null tant qu'ils ne sont pas chargés)
    droitsServeur: Set<string> | null = null;
    //Identifiants des rôles, chargés depuis l'API
    roleIds: Record<string, number> = {};
    private alertTimer: any = null;
    menuItemsTop: MenuItem[] = [];
    menuItemsBottom: MenuItem | null = null;
    activeMenu: string = '';
    showRoleDropdown = false;
    
    //Thème
    sidebarCollapsed = false;
    sidebarMobileOpen = false;
    isDark = false;
    helpVisible = false;
    exportMode = 'pdf-selected';
    
    //Fiches
    fiches: FichePoste[] = [];
    fichesFiltrees: FichePoste[] = [];   //Liste après filtre de rôle / recherche
    fichesDuPage: FichePoste[] = [];    //Tranche affichée = fichesFiltrees[page]
    selectedFiches: Set<number> = new Set();
    isSelectionMode = false;
    ficheDetail: FichePoste | null = null;
    isLoading = false;
    isLoadingFiches = false;
    isLoadingUsers = false;
    isLoadingAudit = false;
    erreurChargement = '';
    rechercheEffectuee = false; // true = afficher résultats, false = afficher formulaire
    
    //Pagination
    pageCourante = 1;
    get totalPages(): number { return Math.ceil(this.fichesFiltrees.length / PAGE_SIZE) || 1;}
    get pages(): number[] { return Array.from({length: this.totalPages}, (_, i) => i+1);}
    
    //Audit
    auditLogs: AuditEntry[] = [];
    //Versions d'une fiche (page « Version »)
    versions: VersionHistorique[] = [];
    isLoadingVersions = false;
    versionOuverte: number | null = null;
    versionAvant: number | null = null;
    versionApres: number | null = null;
    comparaison: VersionComparison | null = null;
    isComparing = false;
    //Refus d'une fiche (motif obligatoire)
    refusVisible = false;
    refusMotif = '';
    refusSoumis = false;
    refusIds: number[] = [];
    selectedFicheVersion: FichePoste | null = null;
    auditSearchForm!: FormGroup;
    auditActions = [
        'CREATE_FICHE', 'EDIT_FICHE', 'SUBMIT_FICHE', 'VALIDATE_FICHE', 'APPROVE_FICHE', 'REJECT_FICHE',
        'ARCHIVE_FICHE', 'EXPORT_PDF', 'EXPORT_EXCEL',
        'LOGIN_SUCCESS', 'LOGIN_FAILED', 'ACCESS_DENIED', 'USER_DISABLED', 'USER_ENABLED'
    ];
    readonly ACTION_LABELS: Record<string, string> = {
        'CREATE_FICHE': 'Création d\'une fiche', 
        'EDIT_FICHE': 'Modification d\'une fiche', 
        'SUBMIT_FICHE': 'Soumission d\'une fiche',
        'VALIDATE_FICHE': 'Validation d\'une fiche', 
        'APPROVE_FICHE': 'Approbation d\'une fiche',
        'REJECT_FICHE': 'Refus d\'une fiche',
        'ARCHIVE_FICHE': 'Archivage d\'une fiche', 
        'EXPORT_PDF': 'Export PDF', 
        'EXPORT_EXCEL': 'Export Excel',
        'LOGIN_SUCCESS': 'Connexion réussie', 
        'LOGIN_FAILED': 'Tentative de connexion échouée', 
        'ACCESS_DENIED': 'Accès refusé',
        'USER_DISABLED': 'Désactivation d\'un compte',
        'USER_ENABLED': 'Réactivation d\'un compte',
    }
    
    //Formulaires
    ficheForm!: FormGroup;
    ficheToEdit: FichePoste | null = null;
    searchForm!: FormGroup;
    userForm!: FormGroup;
    modifierUserForm!: FormGroup;
    passwordUserForm!: FormGroup;
    formSoumis = false; //Déclenche l'affichage des erreurs de validation

    //Données
    statutOptions = ['Brouillon', 'Soumise', 'Refusée', 'En validation', 'Validée', 'Archivée'];
    intitulesUniques: string[] = [];
    techniquesUniques: string[] = [];
    comportementalesUniques: string[] = [];
    directionsUniques: string[] = [];
    deptUniques: string[] = [];
    utilisateurs: Utilisateur[] = [];
    selectedUserId: number | null = null;
    rolesDisponibles: RoleApp[] = ['RH', 'MANAGER', 'DCH', 'AGENT', 'AUDIT', 'ADMIN'];
    selectedNewRole: RoleApp | null = null;
    assignStep = 1;
    retirerRoleStep = 1;
    selectedRoleToRemove: string | null = null;
    modifierUserStep = 1;
    passwordUserStep = 1;


    //Description pour menu aide
    helpMenuDescriptions: Record<string, string> = {
    'creer':      'Créez une nouvelle fiche de poste en remplissant le formulaire.',
    'modifier':   'Modifiez une fiche existante après l\'avoir sélectionnée dans la grille.',
    'archiver':   'Archivez une fiche validée pour la conserver sans la rendre active.',
    'valider':    'Validez les fiches soumises pour les faire avancer.',
    'approuver':  'Approuvez les fiches validées pour les rendre officielles.',
    'historique': 'Consultez le journal de toutes les actions de modification des fiches.',
    'consulter':  'Consultez les fiches de poste disponibles selon votre rôle.',
    'version':    'Consultez les versions d\'une fiche, leur contenu complet, et comparez-en deux.',
    'rechercher': 'Recherchez une fiche par intitulé, direction, département, statut et compétences.',
    'exporter':   'Exportez les fiches en PDF ou Excel selon votre sélection.',
    'creer-user': 'Créez un nouveau compte utilisateur dans le système.',
    'modifier-user': 'Sélectionnez un utilisateur puis modifiez son nom ou son adresse email.',
    'password-user': 'Sélectionnez un utilisateur puis définissez un nouveau mot de passe pour son compte.',
    'supprimer':  'Supprimez un utilisateur du système définitivement.',
    'assigner':   'Assignez ou modifiez le rôle d\'un utilisateur existant.',
    'retirer-role': 'Sélectionnez un utilisateur puis retirer-lui un rôle parmi ceux qui lui sont assignés.',
    };


    //Alertes
    alertMsg = '';
    alertType: 'success' | 'error' = 'success';

    //Confirmation
    confirmation: ConfirmationConfig = {...CONFIRMATION_VIDE};

    constructor(
        private authSvc: AuthService, 
        private ficheSvc: FicheService, 
        private auditSvc: AuditService, 
        private userSvc: UtilisateurService,
        private fb: FormBuilder,
        private router: Router 
    ) {}

    ngOnInit(): void {
        const user = this.authSvc.getCurrentUser();
        if (!user) {this.router.navigate(['/login']); return;}
        if (!user.roles || user.roles.length === 0) {
            this.showAlert('Votre compte n\'a aucun rôle assigné. Contactez un administrateur','error');
            this.authSvc.logout();
            this.router.navigate(['/login'], {
                state: { error: 'Votre compte n\'a aucun rôle assigné. Contactez un administrateur'}
            });
            return;
        }
        this.currentUser = user;
        this.initForms();
        //Les droits réels viennent du serveur ; en cas d'échec on garde la table locale (le serveur reste maître)
        this.userSvc.getAccessMatrix().subscribe({
            next: (m) => {
                this.droitsServeur = new Set(Object.keys(m).filter(k => m[k] && k.startsWith('CAN_')).map(k => k.substring(4)));
                this.demarrer(user.roles);
            },
            error: () => this.demarrer(user.roles)
        });
        if (user.roles.includes('ADMIN')) {
            this.userSvc.getRoles().subscribe({
                next: (roles) => this.roleIds = Object.fromEntries(roles.map(r => [r.name.toUpperCase(), r.id])),
                error: () => this.showAlert('Impossible de charger la liste des rôles.', 'error')
            });
        }
    }

    private demarrer(rolesUtilisateur: string[]): void {
        const savedRole = localStorage.getItem('activeRole');
        const defaultRole = (rolesUtilisateur?.[0] ?? '') as RoleApp;
        this.activeRole = (savedRole && rolesUtilisateur.includes(savedRole))
            ? savedRole as RoleApp
            : defaultRole;
        this.applyRoleSwitch(this.activeRole);
        if (this.activeRole !== 'ADMIN' && this.activeRole !== 'AUDIT') {
            this.loadFiches();
        }
    }

    //Switch de rôle
    applyRoleSwitch(role: RoleApp): void{
        this.activeRole = role;
        const permsDuRole = PERMISSIONS_BY_ROLE[role] ?? [];
        //Intersection avec les droits serveur : l'interface ne propose jamais ce que le serveur refuserait
        this.activeRolePermissions = permsDuRole.filter(p => !this.droitsServeur || this.droitsServeur.has(p));
        localStorage.setItem('activeRole', role);
        
        const all = ALL_MENU_ITEMS.filter(i => this.activeRolePermissions.includes(i.permission));
        this.menuItemsTop = all.filter(i => !i.bottom);
        this.menuItemsBottom = all.find(i => i.bottom) ?? null;

        this.isSelectionMode = false;
        this.selectedFiches = new Set();
        this.ficheToEdit = null;
        this.ficheDetail = null;

        //Vue initiale selon le rôle
        if (role === 'AUDIT') {
            this.activeMenu = '';
            this.loadAuditLogs();
        }
        else if (role === 'ADMIN') {
            this.activeMenu = '';
            this.loadUtilisateurs();
        } else {
            this.activeMenu = '';
        }
    }
    switchRole(role: RoleApp): void{
        this.showRoleDropdown = false;
        this.applyRoleSwitch(role);
        if (role !== 'ADMIN' && role !== 'AUDIT') this.loadFiches();
    }
    castRole(role: string): RoleApp {return role as RoleApp;}
    can(permission: Permission): boolean {
        return this.activeRolePermissions.includes(permission);
    }

    //Navigation Menu
    onMenuClick(menuId: string): void {
        this.sidebarMobileOpen = false;
        if (menuId === 'home') {
            this.activeMenu = '';
            this.isSelectionMode = false;
            this.selectedFiches = new Set();
            this.ficheToEdit = null;
            this.ficheForm.reset();
            this.formSoumis = false;
            if (this.activeRole === 'ADMIN') {
                this.loadUtilisateurs();
            } else if (this.activeRole === 'AUDIT') {
                this.loadAuditLogs()
            } else {
                this.appliquerFilterEtPaginer(this.getDefaultFiches());
            }
            return;
        }
        if (menuId === 'selectionner') {
            this.isSelectionMode = !this.isSelectionMode;
            this.activeMenu = !this.isSelectionMode ? 'selectionner' : '';
            if (!this.isSelectionMode) {
                this.selectedFiches = new Set();
            } else {
                this.appliquerFilterEtPaginer(this.getDefaultFiches());
            }
            return;
        }

        //Réinitialisation générale
        this.activeMenu = menuId;
        this.isSelectionMode = false;
        this.selectedFiches = new Set();
        this.ficheToEdit = null;
        this.formSoumis = false;

        switch (menuId) {
            case 'creer':
                this.ficheToEdit = null;
                this.ficheForm.reset();
                this.configurerMotif(false);
                break;
            case 'modifier':
                this.ficheToEdit = null;
                this.appliquerFilterEtPaginer(this.getDefaultFiches());
                break;
            case 'archiver':
                this.isSelectionMode = true;
                //Seule une fiche validée peut être archivée (un brouillon se supprime)
                this.appliquerFilterEtPaginer(this.fiches.filter(f => f.statut === 'Validée'));
                break;
            case 'soumettre':
                this.isSelectionMode = true;
                //Le RH soumet au manager les brouillons qu'il a terminés
                this.appliquerFilterEtPaginer(this.fiches.filter(f => f.statut === 'Brouillon'));
                break;
            case 'valider':
                this.isSelectionMode = true;
                //Le manager ne voit que les fiches soumises qu'il n'a pas créées
                this.appliquerFilterEtPaginer(this.fichesAValider);
                break;
            case 'approuver':
                this.isSelectionMode = true;
                this.appliquerFilterEtPaginer(this.fichesAApprouver);
                break;
            case 'rechercher':
                this.searchForm.reset();
                this.rechercheEffectuee = false;
                this.appliquerFilterEtPaginer(this.getDefaultFiches());
                break;
            case 'exporter':
                this.exportMode = 'pdf-selected';
                this.isSelectionMode = true;
                this.appliquerFilterEtPaginer(this.getDefaultFiches());
                break;
            case 'historique':
                this.loadAuditLogs();
                break;
            case 'consulter':
                if (this.fiches.length === 0) {
                    this.loadFiches();
                } else {
                    this.appliquerFilterEtPaginer([...this.fiches]);
                }
                break;
            case 'version':
                this.selectedFicheVersion = null;
                this.versions = [];
                this.comparaison = null;
                if (this.fiches.length === 0) {
                    this.loadFiches();
                } else {
                    this.appliquerFilterEtPaginer([...this.fiches]);
                }
                break;
            case 'creer-user':
            case 'supprimer':
            case 'assigner':
                this.assignStep = 1;
                this.selectedUserId = null;
                this.selectedNewRole = null;
                this.userForm.reset();
                this.loadUtilisateurs();
                break;
            case 'retirer-role':
                this.retirerRoleStep = 1;
                this.selectedUserId = null;
                this.selectedRoleToRemove = null;
                this.loadUtilisateurs();
                break;
            case 'modifier-user':
                this.modifierUserStep = 1;
                this.selectedUserId = null;
                this.loadUtilisateurs();
                break;
            case 'password-user':
                this.passwordUserStep = 1;
                this.selectedUserId = null;
                this.loadUtilisateurs();
                break;
            default:
                this.appliquerFilterEtPaginer(this.getDefaultFiches());
        }
    }
    //Chargement des données
    loadFiches(): void {
        this.isLoadingFiches = true;
        this.erreurChargement = '';
        //Timeout de sécurité de 15 secondes
        const timeout = setTimeout(() => {
            if (this.isLoadingFiches) {
                this.isLoadingFiches = false;
                this.erreurChargement = 'Le serveur est momentanément indisponible. Réessayez dans quelques instants ; si le problème persiste, contactez le support informatique.';
            }
        }, 15000);
        this.ficheSvc.getAllFiches().subscribe({
            next : fiches => {
                clearTimeout(timeout);
                this.fiches = fiches;
                this.intitulesUniques = [...new Set(fiches.map(f => f.intitule_poste).filter(Boolean))]
                this.techniquesUniques = [...new Set(fiches.map(f => f.competences_techniques).filter(Boolean))]
                this.comportementalesUniques = [...new Set(fiches.map(f => f.competences_comportementales).filter(Boolean))]
                this.directionsUniques = [...new Set(fiches.map(f => f.direction).filter(Boolean))];
                this.deptUniques = [...new Set(fiches.map(f => f.departement).filter(Boolean))];
                if ((this.activeMenu === '' || this.showGrid) && this.activeRole !== 'ADMIN') {
                    const fiches = (this.activeMenu === 'consulter' || this.activeMenu === 'version') && this.activeRole === 'AUDIT'
                        ? [...this.fiches]
                        : this.getDefaultFiches();
                    this.appliquerFilterEtPaginer(fiches);
                }
                this.isLoadingFiches = false;
            },
            error: () => {
                clearTimeout(timeout);
                this.erreurChargement = 'Le serveur est momentanément indisponible. Réessayez dans quelques instants ; si le problème persiste, contactez le support informatique.';
                this.isLoadingFiches = false;
            }
        });
    }
    loadUtilisateurs(): void {
        this.isLoadingUsers = true;
        this.userSvc.getAll().subscribe({
            next: users => { this.utilisateurs = users; this.isLoadingUsers = false; },
            error: () => { this.showAlert('Impossible de charger les utilisateurs.', 'error'); this.isLoadingUsers = false; }
        });
    }
    loadAuditLogs(): void {
        this.isLoadingAudit = true;
        this.auditSvc.getAllLogs().subscribe({
            next: logs => { this.auditLogs = logs; this.isLoadingAudit = false; },
            error: () => { this.showAlert('Erreur lors du chargement de l\'historique.', 'error'); this.isLoadingAudit = false; }
        });
    }


    getDefaultFiches(): FichePoste[] {
        return this.can('READ_ONLY') && !this.can('CREATE_FICHE')
            ? this.fiches.filter(f => f.statut === 'Validée')
            : [...this.fiches];
    }

    //Pagination
    appliquerFilterEtPaginer(liste: FichePoste[]): void {
        this.fichesFiltrees = liste;
        this.pageCourante = 1;
        this.majPage();
    }

    majPage(): void{
        const debut = (this.pageCourante - 1) * PAGE_SIZE;
        this.fichesDuPage = this.fichesFiltrees.slice(debut, debut + PAGE_SIZE);
    }

    allerPage (p: number): void {
        if (p < 1 || p > this.totalPages) return;
        this.pageCourante = p;
        this.majPage();
    }

    //Sélection des fiches
    toggleSelect(ficheId: number): void {
        const next = new Set(this.selectedFiches);
        next.has(ficheId) ? next.delete(ficheId) : next.add(ficheId);
        this.selectedFiches = next;
    }
    isSelected(ficheId: number): boolean {return this.selectedFiches.has(ficheId);}
    get selectedCount(): number {return this.selectedFiches.size;}

    //Détail fiche
    openDetail(fiche: FichePoste): void {
        if (this.isSelectionMode) { this.toggleSelect(fiche.fiche_id); return;}
        this.ficheDetail = fiche;
    }
    closeDetail(): void {this.ficheDetail = null;}

    //Actions sur les fiches
    //Applique une action du workflow à toutes les fiches sélectionnées
    private traiterSelection(action: (id: number) => Observable<FichePoste>, libelle: string): void {
        const ids = [...this.selectedFiches];
        if (!ids.length) { this.showAlert('Sélectionnez au moins une fiche.', 'error'); return; }
        this.isLoading = true;
        let ok = 0;
        const erreurs: string[] = [];
        const fin = () => {
            if (ok + erreurs.length < ids.length) return;
            this.isLoading = false;
            this.selectedFiches = new Set();
            this.isSelectionMode = false;
            this.activeMenu = '';
            this.loadFiches();
            if (erreurs.length === 0) {
                this.showAlert(`${ok} fiche(s) ${libelle}.`, 'success');
            } else {
                this.showAlert(`${ok} fiche(s) ${libelle}, ${erreurs.length} erreur(s) : ${erreurs[0]}`, 'error');
            }
        };
        ids.forEach(id => action(id).subscribe({
            next: () => { ok++; fin(); },
            error: (e: HttpErrorResponse) => { erreurs.push(this.messageErreur(e, 'Opération impossible.')); fin(); }
        }));
    }
    onSoumettre(): void { this.traiterSelection(id => this.ficheSvc.soumettreFiche(id), 'soumise(s) au manager'); }
    onValider(): void { this.traiterSelection(id => this.ficheSvc.validerFiche(id), 'validée(s)'); }
    onApprouver(): void { this.traiterSelection(id => this.ficheSvc.approuverFiche(id), 'approuvée(s)'); }
    onArchiver(): void { this.traiterSelection(id => this.ficheSvc.archiverFiche(id), 'archivée(s)'); }

    //Refus avec motif obligatoire (manager sur une fiche soumise, Direction CH sur une fiche en validation)
    peutRefuser(f: FichePoste): boolean {
        return this.can('REJECT_FICHE')
            && ((f.statut === 'Soumise' && this.can('VALIDATE_FICHE'))
                || (f.statut === 'En validation' && this.can('APPROVE_FICHE')));
    }
    get isRefusable(): boolean {
        const choisies = [...this.selectedFiches].map(id => this.fichesFiltrees.find(f => f.fiche_id === id));
        return choisies.length > 0 && choisies.every(f => !!f && this.peutRefuser(f));
    }
    ouvrirRefus(ids?: number[]): void {
        const cibles = ids ?? [...this.selectedFiches];
        if (!cibles.length) { this.showAlert('Sélectionnez au moins une fiche.', 'error'); return; }
        this.refusIds = cibles;
        this.refusMotif = '';
        this.refusSoumis = false;
        this.refusVisible = true;
    }
    annulerRefus(): void { this.refusVisible = false; }
    confirmerRefus(): void {
        this.refusSoumis = true;
        const motif = this.refusMotif.trim();
        if (!motif) return;
        this.refusVisible = false;
        this.selectedFiches = new Set(this.refusIds);
        this.traiterSelection(id => this.ficheSvc.refuserFiche(id, motif), 'refusée(s)');
    }
    onModifierFromDetail(): void{
        if (!this.ficheDetail) return;
        const fiche = this.ficheDetail;
        this.closeDetail();
        this.activeMenu = 'modifier';
        this.ouvrirEdition(fiche);
    }
    onSupprimerFromDetail(): void {
        if(!this.ficheDetail) return;
        this.ficheSvc.deleteFiche(this.ficheDetail.fiche_id).subscribe({
            next: () => { this.showAlert('Fiche supprimée.','success'); this.closeDetail(); this.loadFiches();},
            error: (e: HttpErrorResponse) => this.showAlert(this.messageErreur(e, 'Erreur lors de la suppression.'), 'error')
        });
    }

    onSelectForEdit(fiche: FichePoste): void {
        this.ouvrirEdition(fiche);
    }

    //Brouillon, Refusée (reprise) et Validée sont modifiables ; une fiche validée exige un motif
    private ouvrirEdition(fiche: FichePoste): void {
        if (fiche.statut !== 'Brouillon' && fiche.statut !== 'Refusée' && fiche.statut !== 'Validée') {
            this.showAlert(`Une fiche « ${fiche.statut} » ne peut pas être modifiée.`, 'error');
            return;
        }
        this.ficheToEdit = fiche;
        this.isSelectionMode = false;
        this.selectedFiches = new Set();
        this.formSoumis = false;
        this.populateForm(fiche);
        this.configurerMotif(fiche.statut === 'Validée');
    }

    private configurerMotif(requis: boolean): void {
        const ctrl = this.ficheForm.get('motif_modification');
        ctrl?.setValidators(requis ? [Validators.required, Validators.maxLength(255)] : [Validators.maxLength(255)]);
        ctrl?.updateValueAndValidity();
    }
    get motifRequis(): boolean { return this.ficheToEdit?.statut === 'Validée'; }

    //Formulaires
    initForms(): void {
        this.ficheForm = this.fb.group({
            intitule_poste: ['', [Validators.required, Validators.maxLength(50)]],
            direction: ['', [Validators.required, Validators.maxLength(50)]],
            departement: ['', [Validators.required, Validators.maxLength(50)]],
            service: ['', Validators.maxLength(50)],
            rattachement_hierarchique: ['', Validators.maxLength(40)],
            mission_principale: ['', [Validators.required, Validators.maxLength(500)]],
            activites_detaillees: ['', Validators.maxLength(1000)],
            responsabilites: ['', Validators.maxLength(1000)],
            competences_techniques: ['', Validators.maxLength(1000)],
            competences_comportementales: ['', Validators.maxLength(1000)],
            niveau_etudes: ['', Validators.maxLength(50)],
            experience_minimale: ['', Validators.maxLength(50)],
            certifications: ['', Validators.maxLength(255)],
            kpis: ['', Validators.maxLength(255)],
            risques: ['', Validators.maxLength(255)],
            motif_modification: ['', Validators.maxLength(255)]
        });
        this.searchForm = this.fb.group({
            intitulePoste: [''],
            direction: [''],
            departement: [''],
            statut: [''],
            competencesTechniques: [''],
            competencesComportementales: ['']
        });
        this.userForm = this.fb.group({
            username: ['', [Validators.required, Validators.maxLength(30)]],
            email: ['', [Validators.required, Validators.email, Validators.maxLength(50)]],
            password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72), Validators.pattern(MOT_DE_PASSE_ROBUSTE)]] 
        });
        this.modifierUserForm = this.fb.group({
            username: ['', [Validators.required, Validators.maxLength(30)]],
            email: ['', [Validators.required, Validators.email, Validators.maxLength(50)]],
        });
        this.passwordUserForm = this.fb.group({
            newPassword: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72), Validators.pattern(MOT_DE_PASSE_ROBUSTE)]], 
            confirmPassword: ['', [Validators.required]] 
        }, {validators: this.passwordsMatchValidator});
        this.auditSearchForm = this.fb.group({
            action: [''],
            startDate: [''],
            endDate: ['']
        });
    }
    //Helper pour afficher une erreur de validation dans le template
    champInvalide(form: FormGroup, champ: string): boolean {
        const ctrl = form.get(champ);
        return !!ctrl && ctrl.invalid && (ctrl.touched || this.formSoumis);
    }
    //Message d'erreur selon le type de validation
    erreurChamp(form: FormGroup, champ: string): string{
        const ctrl = form.get(champ);
        if (!ctrl || !ctrl.errors) return '';
        if (ctrl.errors['required']) return 'Ce champ est obligatoire.';
        if (ctrl.errors['email']) return 'Adresse email invalide';
        if (ctrl.errors['minlength']) return `Minimum ${ctrl.errors['minlength'].requiredLength} caractères`;
        if (ctrl.errors['maxlength']) return `Maximum ${ctrl.errors['maxlength'].requiredLength} caractères`;
        return '';
    }

    passwordsMatchValidator(group: AbstractControl) {
        const pw = group.get('newPassword')?.value;
        const cpw = group.get('confirmPassword')?.value;
        return pw === cpw ? null : { passwordsMismatch: true};
    }

    populateForm(fiche: FichePoste): void{
        this.ficheForm.patchValue({
            intitule_poste: fiche.intitule_poste,
            direction: fiche.direction,
            departement: fiche.departement,
            service: fiche.service,
            rattachement_hierarchique: fiche.rattachement_hierarchique,
            mission_principale: fiche.mission_principale,
            activites_detaillees: fiche.activites_detaillees,
            responsabilites: fiche.responsabilites,
            competences_techniques: fiche.competences_techniques,
            competences_comportementales: fiche.competences_comportementales,
            niveau_etudes: fiche.niveau_etudes,
            experience_minimale: fiche.experience_minimale,
            certifications: fiche.certifications,
            kpis: fiche.kpis,
            risques: fiche.risques,
            motif_modification: ''
        });
    }

    onSubmitFiche(): void {
        this.formSoumis = true;
        if (this.ficheForm.invalid) {
            const motifManquant = this.ficheForm.get('motif_modification')?.invalid && this.motifRequis;
            this.showAlert(motifManquant
                ? 'Le motif de la modification est obligatoire pour une fiche validée.'
                : 'Veuillez corriger les champs en erreur.', 'error');
            return;
        }
        const data = { ...this.ficheForm.value };
        data.motif_modification = (data.motif_modification ?? '').trim() || null;
        const cible = this.ficheToEdit;
        if (cible) {
            this.ficheSvc.updateFiche(cible.fiche_id, data, cible.version).subscribe({
                next: maj => {
                    this.showAlert(maj.version === cible.version
                        ? 'Aucune modification détectée : aucune nouvelle version créée.'
                        : `Fiche modifiée : version ${maj.version} enregistrée.`, 'success');
                    this.loadFiches();
                    this.ficheToEdit = null;
                    this.ficheForm.reset();
                    this.formSoumis = false;
                    this.activeMenu = '';
                },
                error: (e: HttpErrorResponse) => this.showAlert(this.messageErreur(e, 'Erreur lors de la modification.'), 'error')
            });
        } else {
            this.ficheSvc.createFiche(data).subscribe({
                next:  () => {
                    this.showAlert('Fiche créée avec succès.', 'success');
                    this.loadFiches();
                    this.ficheForm.reset();
                    this.formSoumis = false;
                    this.activeMenu = '';
                },
                error: (e: HttpErrorResponse) => this.showAlert(this.messageErreur(e, 'Erreur lors de la création.'), 'error')
            });
        }
    }
    //Recherche
    onSearch(): void {
        const raw = this.searchForm.value;
        const critere: Record<string, string> = {};
        Object.keys(raw).forEach(k => {
            if (raw[k] !== null && raw[k] !== undefined && raw[k] !== ''){
                critere[k] = raw[k];
            }
        });
        this.derniersCriteres = critere;
        this.ficheSvc.searchFiches(critere as any).subscribe({
            next: results => {
                this.appliquerFilterEtPaginer(results);
                this.rechercheEffectuee = true;   // ← bascule vers la grille
            },
            error: (e: HttpErrorResponse) => this.showAlert(this.messageErreur(e, 'Erreur lors de la recherche'), 'error')
        });
    }

    reinitRecherche(): void {
        this.searchForm.reset();
        this.rechercheEffectuee = false;          // ← retour au formulaire
        this.appliquerFilterEtPaginer(this.getDefaultFiches());
    }

    //Versions / Audit
    auditLogsRecherche: AuditEntry[] | null = null; // null = pas de recherche active dans historique

    onSearchAudit(): void {
        const { action, startDate, endDate } = this.auditSearchForm.value;
        // Cas 1 : plage de dates
        if (startDate && endDate) {
            this.isLoadingAudit = true;
            // Convertir en format ISO sans timezone (LocalDateTime Spring)
            const start = new Date(startDate).toISOString().slice(0, 19);
            const end   = new Date(endDate).toISOString().slice(0, 19);
            this.auditSvc.getLogsByDateRange(start, end).subscribe({
                next: logs => {
                    // Stocker dans auditLogsRecherche — NE PAS toucher auditLogs
                    this.auditLogsRecherche = action
                        ? logs.filter((l: AuditEntry) => l.action === action)
                        : logs;
                    this.isLoadingAudit = false;
                },
                error: () => { this.showAlert('Erreur recherche audit.', 'error'); this.isLoadingAudit = false; }
            });
            return;
        }
        // Cas 2 : action seule — filtre local, pas d'appel backend
        if (action) {
            this.auditLogsRecherche = this.auditLogs.filter(l => l.action === action);
            return;
        }
        // Cas 3 : aucun filtre — réinitialiser
        this.auditLogsRecherche = null;
    }

    reinitAudit(): void {
        this.auditSearchForm.reset();
        this.filtreHistoriqueFicheId = null;
        this.auditLogsRecherche = null;
        this.loadAuditLogs();
    }

    onSelectFicheVersion(fiche: FichePoste): void {
        this.selectedFicheVersion = fiche;
        this.versions = [];
        this.comparaison = null;
        this.versionOuverte = null;
        this.versionAvant = null;
        this.versionApres = null;
        this.isLoadingVersions = true;
        this.ficheSvc.getVersions(fiche.fiche_id).subscribe({
            next: liste => {
                //La plus récente en premier
                this.versions = [...liste].sort((a, b) => b.version.numero_version - a.version.numero_version);
                if (this.versions.length > 0) {
                    this.versionOuverte = this.versions[0].version.numero_version;
                    this.versionApres = this.versions[0].version.numero_version;
                }
                if (this.versions.length > 1) {
                    this.versionAvant = this.versions[1].version.numero_version;
                }
                this.isLoadingVersions = false;
            },
            error: (e: HttpErrorResponse) => {
                this.isLoadingVersions = false;
                this.showAlert(this.messageErreur(e, 'Impossible de charger les versions.'), 'error');
            }
        });
    }

    basculerVersion(numero: number): void {
        this.versionOuverte = this.versionOuverte === numero ? null : numero;
    }

    comparer(): void {
        if (!this.selectedFicheVersion || this.versionAvant == null || this.versionApres == null) {
            this.showAlert('Choisissez deux versions à comparer.', 'error');
            return;
        }
        if (this.versionAvant === this.versionApres) {
            this.showAlert('Choisissez deux versions différentes.', 'error');
            return;
        }
        this.isComparing = true;
        this.ficheSvc.compareVersions(this.selectedFicheVersion.fiche_id, this.versionAvant, this.versionApres).subscribe({
            next: c => { this.comparaison = c; this.isComparing = false; },
            error: (e: HttpErrorResponse) => {
                this.isComparing = false;
                this.showAlert(this.messageErreur(e, 'Comparaison impossible.'), 'error');
            }
        });
    }

    get champsModifies(): ChampDiff[] {
        return this.comparaison?.champs.filter(c => c.modifie) ?? [];
    }

    //Contenu d'une version sous forme de lignes libellé / valeur
    contenuVersion(v: FicheVersion): { libelle: string; valeur: string }[] {
        const brut = v as unknown as Record<string, string | null>;
        return CHAMPS_VERSION.map(([cle, libelle]) => ({ libelle, valeur: brut[cle] ?? '' }));
    }

    // Journal principal (accueil AUDIT) — TOUS les logs, aucun filtre appliqué
    get auditLogsFiltres(): AuditEntry[] {
        return this.filtreAlerteAudit ?? this.auditLogs;
    }

    // ================= Alertes selon le rôle =================
    //Fiches qui attendent une décision de l'utilisateur connecté
    private estMoi(idUtilisateur?: number | null): boolean {
        return idUtilisateur != null && idUtilisateur === this.currentUser?.id;
    }
    get fichesAValider(): FichePoste[] {
        return this.fiches.filter(f => f.statut === 'Soumise' && !this.estMoi(f.createurId));
    }
    get fichesAApprouver(): FichePoste[] {
        return this.fiches.filter(f => f.statut === 'En validation'
            && !this.estMoi(f.createurId) && !this.estMoi(f.validateurId));
    }
    get fichesRefuseesAReprendre(): FichePoste[] {
        return this.fiches.filter(f => f.statut === 'Refusée');
    }
    get alertesFiches(): { texte: string; nombre: number; ouvrir: () => void }[] {
        const alertes: { texte: string; nombre: number; ouvrir: () => void }[] = [];
        if (this.activeRole === 'RH' && this.fichesRefuseesAReprendre.length) {
            alertes.push({ nombre: this.fichesRefuseesAReprendre.length,
                texte: 'fiche(s) refusée(s) à reprendre : consultez le motif, corrigez puis soumettez de nouveau.',
                ouvrir: () => { this.activeMenu = 'modifier'; this.appliquerFilterEtPaginer(this.fichesRefuseesAReprendre); } });
        }
        if (this.activeRole === 'MANAGER' && this.fichesAValider.length) {
            alertes.push({ nombre: this.fichesAValider.length, texte: 'fiche(s) soumise(s) en attente de votre validation.',
                ouvrir: () => this.onMenuClick('valider') });
        }
        if (this.activeRole === 'DCH' && this.fichesAApprouver.length) {
            alertes.push({ nombre: this.fichesAApprouver.length, texte: 'fiche(s) en attente de votre approbation.',
                ouvrir: () => this.onMenuClick('approuver') });
        }
        return alertes;
    }

    //Alertes de sécurité de l'Auditeur, calculées à partir du journal d'audit (règles simples et vérifiables)
    static readonly SEUIL_ECHECS = 3;            //échecs de connexion sur un même compte en 15 minutes
    static readonly SEUIL_EXPORTS = 5;           //exports par une même personne dans la journée
    filtreAlerteAudit: AuditEntry[] | null = null;
    titreAlerteAudit = '';
    get alertesSecurite(): { texte: string; entrees: AuditEntry[] }[] {
        const alertes: { texte: string; entrees: AuditEntry[] }[] = [];
        const depuis24h = Date.now() - 24 * 3600 * 1000;
        const recents = this.auditLogs.filter(l => new Date(l.dateAction).getTime() >= depuis24h);

        const refus = recents.filter(l => l.action === 'ACCESS_DENIED');
        if (refus.length) {
            alertes.push({ texte: `${refus.length} accès refusé(s) au cours des dernières 24 heures`, entrees: refus });
        }

        const echecs = recents.filter(l => l.action === 'LOGIN_FAILED');
        const parCompte = this.grouper(echecs, l => l.userNom ?? 'adresse inconnue');
        parCompte.forEach((liste, compte) => {
            const dates = liste.map(l => new Date(l.dateAction).getTime()).sort((a, b) => a - b);
            const rafale = dates.some((t, i) => i + DashboardComponent.SEUIL_ECHECS - 1 < dates.length
                && dates[i + DashboardComponent.SEUIL_ECHECS - 1] - t <= 15 * 60 * 1000);
            if (rafale) {
                alertes.push({ texte: `${liste.length} échecs de connexion sur le compte « ${compte} »`, entrees: liste });
            }
        });

        const exports = recents.filter(l => l.action === 'EXPORT_PDF' || l.action === 'EXPORT_EXCEL');
        this.grouper(exports, l => l.userNom ?? '—').forEach((liste, auteur) => {
            if (liste.length >= DashboardComponent.SEUIL_EXPORTS) {
                alertes.push({ texte: `${liste.length} exports effectués par « ${auteur} » en 24 heures`, entrees: liste });
            }
        });
        return alertes;
    }
    private grouper(liste: AuditEntry[], cle: (l: AuditEntry) => string): Map<string, AuditEntry[]> {
        const m = new Map<string, AuditEntry[]>();
        liste.forEach(l => m.set(cle(l), [...(m.get(cle(l)) ?? []), l]));
        return m;
    }
    voirAlerteAudit(alerte: { texte: string; entrees: AuditEntry[] }): void {
        this.filtreAlerteAudit = alerte.entrees;
        this.titreAlerteAudit = alerte.texte;
    }
    effacerFiltreAudit(): void {
        this.filtreAlerteAudit = null;
        this.titreAlerteAudit = '';
    }

    // Historique (menu historique/version) — filtre par fiche ID indépendant
    filtreHistoriqueFicheId: number | null = null;

    // Historique (menu historique) — utilise auditLogsRecherche si recherche active, sinon auditLogs
    readonly ACTIONS_HISTORIQUE = ['CREATE_FICHE', 'EDIT_FICHE'];
    get auditLogsHistoriqueFiltres(): AuditEntry[] {
        const base = this.auditLogsRecherche
            ?? this.auditLogs.filter(l => this.ACTIONS_HISTORIQUE.includes(l.action));
        if (this.filtreHistoriqueFicheId == null) return base;
        return base.filter(l => l.ficheId === +this.filtreHistoriqueFicheId!);
    }

    get ficheIdsUniques(): number[] {
        return [...new Set(this.auditLogs.map(l => l.ficheId).filter((id): id is number => id != null))].sort((a,b) => a-b);
    }

    get isValidee(): boolean {
        return [...this.selectedFiches].every(id =>
            this.fichesFiltrees.find(x => x.fiche_id === id)?.statut === 'Validée'
        );
    }

    get isBrouillon(): boolean {
        return [...this.selectedFiches].every(id => 
            this.fichesFiltrees.find(x => x.fiche_id === id)?.statut === 'Brouillon'
        );
    }

    get isSoumise(): boolean {
        return [...this.selectedFiches].every(id =>
            this.fichesFiltrees.find(x => x.fiche_id === id)?.statut === 'Soumise'
        );
    }

    get isEnValidation(): boolean {
        return [...this.selectedFiches].every(id => 
            this.fichesFiltrees.find(x => x.fiche_id === id)?.statut === 'En validation'
        );
    }


    //Export
    exportPdfSelected(): void{
        const ids = [...this.selectedFiches];
        if (!ids.length) {this.showAlert('Sélectionnez au moins une fiche.', 'error'); return;}
        this.showAlert('Export PDF sélection en cours...', 'success');
        this.ficheSvc.exportPdfSelected(ids).subscribe({
            next: blob => {
                this.downloadBlob(blob, 'fiches-selection.pdf');
                this.showAlert('PDF téléchargé.', 'success');
            },
            error: (e: HttpErrorResponse) => this.showAlert(this.messageErreur(e, 'Erreur lors de l\'export PDF.'), 'error')
        });
    }
    exportPdfAll(): void{
        this.showAlert('Export PDF de toutes les fiches en cours...', 'success');
        this.ficheSvc.exportPdfAll().subscribe({
            next: blob => {
                this.downloadBlob(blob, 'toutes-les-fiches.pdf');
                this.showAlert('PDF téléchargé.', 'success');
            },
            error: (e: HttpErrorResponse) => this.showAlert(this.messageErreur(e, 'Erreur lors de l\'export PDF.'), 'error')
        });
    }
    //Export Excel filtré : résultats de la dernière recherche, ou un statut donné (ex. : fiches validées)
    derniersCriteres: Record<string, string> | null = null;
    exportExcelFiltre(criteres: Record<string, string>, nomFichier = 'fiches.xlsx'): void {
        this.showAlert('Export Excel en cours...', 'success');
        this.ficheSvc.exportExcelFiltre(criteres as any).subscribe({
            next: blob => {
                this.downloadBlob(blob, nomFichier);
                this.showAlert('Excel téléchargé.', 'success');
            },
            error: (e: HttpErrorResponse) => this.showAlert(this.messageErreur(e, 'Erreur lors de l\'export Excel.'), 'error')
        });
    }
    exportExcel(): void{
        this.showAlert('Export Excel en cours...', 'success');
        this.ficheSvc.exportExcel().subscribe({
            next: blob => {
                this.downloadBlob(blob, 'fiches.xlsx');
                this.showAlert('Excel téléchargé.', 'success');
            },
            error: (e: HttpErrorResponse) => this.showAlert(this.messageErreur(e, 'Erreur lors de l\'export Excel.'), 'error')
        });
    }
    onExportClick(): void {
        switch (this.exportMode) {
            case 'pdf-selected': this.exportPdfSelected(); break;
            case 'pdf-all': this.exportPdfAll(); break;
            case 'excel': this.exportExcel(); break;
        }
    }
    private downloadBlob(blob: Blob, filename: string): void{
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url; a.download = filename;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        setTimeout(() => URL.revokeObjectURL(url), 1000);
    }

    //Administration des utilisateurs
    onCreerUser(): void{
        this.formSoumis = true;
        if(this.userForm.invalid) { this.showAlert('Veuillez remplir tous les champs.', 'error'); return;}
        const payload = {
            username: this.userForm.value.username,
            email: this.userForm.value.email,
            password: this.userForm.value.password,
        };
        this.userSvc.create(this.userForm.value).subscribe({
            next:  () => {
                this.showAlert('Utilisateur créé avec succès.', 'success'); 
                this.userForm.reset(); 
                this.formSoumis = false ;
                this.loadUtilisateurs();
            },
            error: (e: HttpErrorResponse) => this.showAlert(this.messageErreur(e, 'Erreur lors de la création de l\'utilisateur.'), 'error')
        });
    }

    onModifierUser(): void{
        if(this.modifierUserStep === 1) {
            if (!this.selectedUserId) { this.showAlert('Sélectionnez un utilisateur.', 'error'); return;}
            const user = this.utilisateurs.find(u => u.id === this.selectedUserId)!;

            
            
            this.modifierUserForm.reset();
            this.modifierUserForm.patchValue({ username: user.username, email: user.email });
            this.formSoumis = false;
            this.modifierUserStep = 2; 

        } else {
            this.formSoumis = true;
            if(this.modifierUserForm.invalid) { this.showAlert('Veuillez remplir tous les champs.', 'error'); return;}
            this.userSvc.update(this.selectedUserId!, this.modifierUserForm.value).subscribe({
                next:  () => {
                    this.showAlert('Utilisateur modifié avec succès.', 'success'); 
                    this.modifierUserStep = 1;
                    this.selectedUserId = null;
                    this.formSoumis = false ;
                    this.loadUtilisateurs();
                },
                error: (e: HttpErrorResponse) => this.showAlert(this.messageErreur(e, 'Erreur lors de la modification de l\'utilisateur.'), 'error')
            });
        }
    }

    onChangerPassword(): void{
        if(this.passwordUserStep === 1) {
            if (!this.selectedUserId) { this.showAlert('Sélectionnez un utilisateur.', 'error'); return;}
            this.passwordUserForm.reset();
            this.passwordUserStep = 2;
        } else {
            this.formSoumis = true;
            if(this.passwordUserForm.invalid) { this.showAlert('Veuillez remplir tous les champs.', 'error'); return;}
            if(this.passwordUserForm.hasError('passwordsMismatch')) {this.showAlert('Les mots de passe ne correspondent pas.', 'error'); return;};
            this.userSvc.changePassword(this.selectedUserId!, {newPassword: this.passwordUserForm.value.newPassword}).subscribe({
                next:  () => {
                    this.showAlert('Mot de passe changé avec succès.', 'success'); 
                    this.passwordUserStep = 1;
                    this.selectedUserId = null;
                    this.formSoumis = false ;
                    this.loadUtilisateurs();
                },
                error: (e: HttpErrorResponse) => this.showAlert(this.messageErreur(e, 'Erreur lors du changement du mot de passe.'), 'error')
            });
        }
    }

    //Un compte n'est jamais supprimé (l'historique doit rester intact) : il est désactivé ou réactivé
    get utilisateurSelectionne(): Utilisateur | undefined {
        return this.utilisateurs.find(u => u.id === this.selectedUserId);
    }
    onSupprimerUser(): void{
        const cible = this.utilisateurSelectionne;
        if(!cible) { this.showAlert('Sélectionnez un utilisateur.', 'error'); return;}
        if (cible.id === this.currentUser?.id) { this.showAlert('Vous ne pouvez pas désactiver votre propre compte.', 'error'); return; }
        const actif = cible.actif !== false;
        const requete = actif ? this.userSvc.desactiver(cible.id) : this.userSvc.reactiver(cible.id);
        requete.subscribe({
            next:  () => {
                this.showAlert(actif ? 'Compte désactivé.' : 'Compte réactivé.', 'success');
                this.selectedUserId = null ;
                this.loadUtilisateurs();
            },
            error: (e: HttpErrorResponse) => this.showAlert(this.messageErreur(e, 'Erreur lors de la mise à jour du compte.'), 'error')
        });
    }

    onAssignerRole(): void{
        if(this.assignStep === 1) {
            if (!this.selectedUserId) { this.showAlert('Sélectionnez un utilisateur.', 'error'); return;}
            this.assignStep = 2;
        } else {
            this.executerAssignation();
        }
    }

    //Si l'administrateur modifie ses propres rôles : mise à jour immédiate du sélecteur de rôle et des droits (sans reconnexion)
    private rafraichirSessionSiMoi(userId: number): void {
        if (userId !== this.currentUser.id) return;
        this.userSvc.me().subscribe({
            next: (moi) => {
                const roles = moi.roles ?? [];
                this.authSvc.updateStoredRoles(roles);
                this.currentUser = { ...this.currentUser, roles };
                this.userSvc.getAccessMatrix().subscribe({
                    next: (m) => {
                        this.droitsServeur = new Set(Object.keys(m).filter(k => m[k] && k.startsWith('CAN_')).map(k => k.substring(4)));
                        this.appliquerDroitsRoleActif();
                    },
                    error: () => this.appliquerDroitsRoleActif()
                });
            },
            error: () => this.showAlert('Rôle modifié, mais la session n\'a pas pu être actualisée. Reconnectez-vous.', 'error')
        });
    }

    //Recalcule menus et droits du rôle actif sans quitter la page courante
    private appliquerDroitsRoleActif(): void {
        const roles = this.currentUser.roles;
        if (!roles.includes(this.activeRole)) {
            this.applyRoleSwitch((roles[0] ?? 'ADMIN') as RoleApp);
            return;
        }
        this.activeRolePermissions = (PERMISSIONS_BY_ROLE[this.activeRole] ?? [])
            .filter(p => !this.droitsServeur || this.droitsServeur.has(p));
        const all = ALL_MENU_ITEMS.filter(i => this.activeRolePermissions.includes(i.permission));
        this.menuItemsTop = all.filter(i => !i.bottom);
        this.menuItemsBottom = all.find(i => i.bottom) ?? null;
    }

    executerAssignation(): void {
        if (!this.selectedNewRole) { this.showAlert('Sélectionnez un rôle.', 'error'); return;}
        const user = this.utilisateurs.find(u => u.id === this.selectedUserId);
        if (!user) { this.showAlert('Utilisateur introuvable', 'error'); return; }
        const roleId = this.roleIds[this.selectedNewRole];
        if (!roleId) { this.showAlert('Rôle inconnu.', 'error'); return; }
        this.userSvc.assignRoleByEmail(user.email, roleId).subscribe({
            next: () => {
                this.showAlert(`Rôle ${this.getRoleLabel(this.selectedNewRole!)} assigné à ${user.username}.`, 'success');
                this.rafraichirSessionSiMoi(user.id);
                this.assignStep = 1;
                this.selectedUserId = null;
                this.selectedNewRole = null;
                this.loadUtilisateurs();
            },
            error: (e: HttpErrorResponse) => this.showAlert(this.messageErreur(e, 'Erreur lors de l\'assignation du rôle.'), 'error')
        });
    }
    onRetirerRole(): void {
        if(this.retirerRoleStep === 1) {
            if (!this.selectedUserId) { this.showAlert('Sélectionnez un utilisateur.', 'error'); return;}
            this.retirerRoleStep = 2;
        } else {     
            if (!this.selectedRoleToRemove) { this.showAlert('Sélectionnez un rôle à retirer.', 'error'); return;}
            const user = this.utilisateurs.find(u => u.id === this.selectedUserId)!;
            if (user.roles.length < 1) { this.showAlert('L\'utilisateur sélectionné n\'a pas de rôle.', 'error'); return;}
            const roleId = this.roleIds[this.selectedRoleToRemove];
            if (!roleId) { this.showAlert('Rôle inconnu.', 'error'); return; }
            this.userSvc.removeRole(this.selectedUserId!, roleId).subscribe({
                next: () => {
                    this.showAlert(`Rôle ${this.getRoleLabel(this.selectedRoleToRemove as RoleApp)} retiré à ${user.username}.`, 'success');
                    this.rafraichirSessionSiMoi(user.id);
                    this.retirerRoleStep = 1;
                    this.selectedUserId = null;
                    this.selectedRoleToRemove = null;
                    this.loadUtilisateurs();
                },
                error: (e: HttpErrorResponse) => this.showAlert(this.messageErreur(e, 'Erreur lors du retrait du rôle.'), 'error')
            });
        }
    }
    getUserRoles(): string[] {
        const user = this.utilisateurs.find(u => u.id === this.selectedUserId);
        return user?.roles ?? [];
    }
    //Modale de confirmation
    demanderConfirmation(action: string, fiche?: FichePoste): void {
        const nb = this.selectedFiches.size;
        const label = fiche? `"${fiche.intitule_poste}"` : `${nb} fiche(s) sélectionnées(s)`;
        switch (action) {
            case 'supprimer-fiche':
                this.confirmation = {visible: true, type: 'danger',
                    titre: 'Supprimer la fiche', message: 'Cette action est irréversible.',
                    details: label, labelOk: 'Supprimer',
                    action: () => {this.ficheDetail = fiche!; this.onSupprimerFromDetail();}
                };
                break;
            case 'archiver-selection':
                this.confirmation = {visible: true, type: 'warning',
                    titre: 'Archiver les fiches', message: 'Ces fiches ne seront plus modifiables.',
                    details: `${nb} fiche(s) sélectionnées(s)`, labelOk: 'Archiver',
                    action: () => this.onArchiver()
                };
                break;
            case 'soumettre':
                this.confirmation = {visible: true, type: 'success',
                    titre: 'Soumettre les fiches', message: 'Elles seront transmises au manager (statut "Soumise") et ne seront plus modifiables pendant le contrôle.',
                    details: `${nb} fiche(s) sélectionnées(s)`, labelOk: 'Soumettre',
                    action: () => this.onSoumettre()
                };
                break;
            case 'soumettre-fiche':
                this.confirmation = {visible: true, type: 'success',
                    titre: 'Soumettre la fiche', message: 'Elle sera transmise au manager (statut "Soumise").',
                    details: label, labelOk: 'Soumettre',
                    action: () => { this.selectedFiches.add(fiche!.fiche_id); this.closeDetail(); this.onSoumettre(); }
                };
                break;
            case 'valider':
                this.confirmation = {visible: true, type: 'success',
                    titre: 'Valider les fiches', message: 'Elles passeront au statut "En validation".',
                    details: `${nb} fiche(s) sélectionnées(s)`, labelOk: 'Valider',
                    action: () => this.onValider()
                };
                break;
            
            case 'approuver':
                this.confirmation = {visible: true, type: 'success',
                    titre: 'Approuver les fiches', message: 'Elles passeront au statut "Validée".',
                    details: `${nb} fiche(s) sélectionnées(s)`, labelOk: 'Approuver',
                    action: () => this.onApprouver()
                };
                break;
            case 'approuver-fiche':
                this.confirmation = {visible: true, type: 'success',
                    titre: 'Approuver la fiche', message: 'Elle passera au statut "Validée".',
                    details: label, labelOk: 'Approuver',
                    action: () => { this.selectedFiches.add(fiche!.fiche_id); this.closeDetail(); this.onApprouver(); }
                };
                break;
            case 'archiver-fiche':
                this.confirmation = {visible: true, type: 'warning',
                    titre: 'Archiver la fiche', message: 'Cette fiche ne sera plus modifiable".',
                    details: label, labelOk: 'Archiver',
                    action: () => { this.selectedFiches.add(fiche!.fiche_id); this.closeDetail(); this.onArchiver(); }
                };
                break
            case 'valider-fiche':
                this.confirmation = {visible: true, type: 'success',
                    titre: 'Valider la fiche', message: 'Elle passera au statut "En validation".',
                    details: label, labelOk: 'Valider',
                    action: () => { this.selectedFiches.add(fiche!.fiche_id); this.closeDetail(); this.onValider(); }
                };
                break;
            case 'supprimer-user':
                const userCible = this.utilisateurSelectionne;
                const desactivation = userCible?.actif !== false;
                this.confirmation = {visible: true, type: desactivation ? 'danger' : 'success',
                    titre: desactivation ? 'Désactiver le compte' : 'Réactiver le compte',
                    message: desactivation
                        ? 'L\'utilisateur ne pourra plus se connecter. Son historique (fiches, versions, audit) est conservé.'
                        : 'L\'utilisateur pourra de nouveau se connecter.',
                    details: userCible ? `${userCible.username} (${userCible.email})` : '',
                    labelOk: desactivation ? 'Désactiver' : 'Réactiver',
                    action: () => this.onSupprimerUser()
                };
                break;
            case 'assigner-role':
                const userAAssigner = this.utilisateurs.find(u => u.id === this.selectedUserId);
                this.confirmation = {visible: true, type: 'success',
                    titre: 'Assigner un rôle',
                    message: `Confirmer l'assignation du rôle "${this.getRoleLabel(this.selectedNewRole!)}"`,
                    details: userAAssigner ? `à ${userAAssigner.username} (${userAAssigner.email})` : '',
                    labelOk: 'Assigner',
                    action: () => this.executerAssignation()
                };
                break;
            case 'retirer-role':
                const userRetirer = this.utilisateurs.find(u => u.id === this.selectedUserId);
                this.confirmation = {visible: true, type: 'danger',
                    titre: 'Retirer un rôle',
                    message: `Retirer du rôle "${this.getRoleLabel(this.selectedRoleToRemove as RoleApp)}" à "${userRetirer?.username}" ?`,
                    details:  'Cette action est réversible via "Assigner un rôle".',
                    labelOk: 'Retirer',
                    action: () => this.onRetirerRole()
                };
                break;
            case 'modifier-user':
                const userAModifier = this.utilisateurs.find(u => u.id === this.selectedUserId);
                this.confirmation = {visible: true, type: 'warning',
                    titre: 'Modifier l\'utilisateur',
                    message: `Cette action est irréversible. L\'utilisateur sera modifié."`,
                    details: userAModifier ? `à ${userAModifier.username} (${userAModifier.email})` : '',
                    labelOk: 'Modifier',
                    action: () => this.onModifierUser()
                };
                break;
            case 'changer-password':
                const changePassword = this.utilisateurs.find(u => u.id === this.selectedUserId);
                this.confirmation = {visible: true, type: 'warning',
                    titre: 'Changer le mot de passe',
                    message: 'Confirmer le change de mot de passe',
                    details: changePassword ? `${changePassword.username} (${changePassword.email})` : '',
                    labelOk: 'Changer',
                    action: () => this.onChangerPassword()
                };
                break;
        }
    }
    executerConfirmation(): void{ const fn = this.confirmation.action; this.annulerConfirmation(); fn();}
    annulerConfirmation(): void{this.confirmation = {...CONFIRMATION_VIDE};}

    // Thème / Deconnexion / Helpers
    toggleSidebar(): void { this.sidebarCollapsed = !this.sidebarCollapsed}
    toggleSidebarMobile(): void { this.sidebarMobileOpen = !this.sidebarMobileOpen}
    toggleTheme(): void {
        const wrapper = document.querySelector('.dashboard-wrapper');
        wrapper?.classList.add('theme-transitioning');
        this.isDark = !this.isDark;
        setTimeout(() => wrapper?.classList.remove('theme-transitioning'), 400);
    }
    logout(): void {this.authSvc.logout(); this.router.navigate(['/login']);}

    //Message d'erreur renvoyé par l'API (format ApiError), sinon message par défaut
    messageErreur(e: HttpErrorResponse, defaut: string): string {
        if (e?.status === 0) return 'Le serveur est momentanément indisponible. Réessayez plus tard ou contactez le support informatique.';
        const corps = e?.error;
        if (corps && typeof corps === 'object') {
            const details = corps.details ? Object.values(corps.details as Record<string, string>).join(' ') : '';
            if (details) return details;
            if (corps.message) return corps.message as string;
        }
        return defaut;
    }

    showAlert(msg: string, type: 'success' | 'error'): void {
        this.alertMsg = msg;
        this.alertType = type;
        if (this.alertTimer) clearTimeout(this.alertTimer);
        this.alertTimer = setTimeout(() => this.alertMsg = '', 4000);
    }

    getIcon(name: string): string {
        return this.isDark ? `assets/icons/${name} white.png` : `assets/icons/${name}.png`;
    }

    getStatutClass(statut: string): string {
        const map: Record<string, string> = {
            'Brouillon': 'statut-brouillon',
            'Soumise': 'statut-soumise',
            'Refusée': 'statut-refusee',
            'En validation': 'statut-en-validation',
            'Validée': 'statut-validee',
            'Archivée': 'statut-archivee',
        };
        return map[statut] ?? '';
    };

    getRoleLabel(role: string): string { return ROLE_LABELS[role as RoleApp] ?? role;}

    @HostListener('document:click', ['$event'])
    onDocClick(e: MouseEvent): void {
        if (!(e.target as HTMLElement).closest('.user-zone')) {
            this.showRoleDropdown = false
        };
    }

    get hasMultipleRoles(): boolean { return (this.currentUser.roles.length ?? 0) > 1;}
    get allRoles(): string[] { return this.currentUser.roles;}

    newSet(...ids: number[]): Set<number> {return new Set(ids);}

    get showGrid(): boolean {
        if (this.activeRole === 'ADMIN') return false;
        if (this.activeRole === 'AUDIT') {
            return this.activeMenu === 'consulter'
                || (this.activeMenu === 'rechercher' && this.rechercheEffectuee)
                || (this.activeMenu === 'version' && !this.selectedFicheVersion);
        }
        return ['', 'soumettre', 'archiver', 'valider', 'approuver',
            'exporter', 'selectionner', 'consulter'].includes(this.activeMenu)
            || (this.activeMenu === 'rechercher' && this.rechercheEffectuee)
            || (this.activeMenu === 'modifier' && !this.ficheToEdit)
            || (this.activeMenu === 'version' && !this.selectedFicheVersion);
    }

    formatDate(dateStr: string): string {
        if(!dateStr) return '';
        const d = new Date(dateStr);
        return d.toLocaleDateString('fr-FR') + ' à ' + d.toLocaleTimeString('fr-FR', {hour:'2-digit', minute:'2-digit'});
    }
}