import { Injectable } from "@angular/core";
import { environment } from "../../environments/environment";
import { HttpClient } from "@angular/common/http";
import { Observable } from "rxjs";
export interface Utilisateur {
    id: number;
    username: string;
    email: string;
    roles: string[];
    actif?: boolean;
}

export interface CreateUserRequest {
    username: string;
    email: string;
    password: string;
}

export interface UpdateUserRequest {
    username: string;
    email: string;
}

export interface ChangePasswordRequest {
    newPassword: string;
}

export interface RoleInfo {
    id: number;
    name: string;
    description?: string;
}
@Injectable({
    providedIn: 'root'
})
export class UtilisateurService {
    //Lien de l'API
    private api = `${environment.apiUrl}/api/utilisateurs`;

    constructor(private http: HttpClient){}

    getAll():Observable<Utilisateur[]>{
        return this.http.get<Utilisateur[]>(this.api);
    }
    
    create(data: CreateUserRequest):Observable<Utilisateur>{
        return this.http.post<Utilisateur>(this.api, data);
    }

    update(id: number, data: UpdateUserRequest):Observable<Utilisateur>{
        return this.http.put<Utilisateur>(`${this.api}/${id}`, data);
    }

    changePassword(id: number, data: ChangePasswordRequest):Observable<void>{
        return this.http.put<void>(`${this.api}/${id}/password`, data,
            { headers: { 'Content-Type': 'application/json' } }
        );
    }

    delete(id: number):Observable<void>{
        return this.http.delete<void>(`${this.api}/${id}`);
    }

    //Un compte n'est jamais supprimé : il est désactivé, puis éventuellement réactivé
    desactiver(id: number):Observable<Utilisateur>{
        return this.http.put<Utilisateur>(`${this.api}/${id}/desactiver`, {});
    }

    reactiver(id: number):Observable<Utilisateur>{
        return this.http.put<Utilisateur>(`${this.api}/${id}/reactiver`, {});
    }

    removeRole(userId: number, roleId: number):Observable<void>{
        return this.http.delete<void>(`${this.api}/${userId}/role/${roleId}`);
    }
    assignRoleByEmail(email: string, roleId: number):Observable<Utilisateur>{
        return this.http.post<Utilisateur>(`${this.api}/role`, {email, roleId});
    }

    //Utilisateur connecté (rôles à jour)
    me(): Observable<Utilisateur>{
        return this.http.get<Utilisateur>(`${this.api}/me`);
    }

    //Liste des rôles (id + nom), pour ne plus coder les identifiants en dur
    getRoles(): Observable<RoleInfo[]>{
        return this.http.get<RoleInfo[]>(`${environment.apiUrl}/api/roles`);
    }

    //Droits réels de l'utilisateur connecté, calculés par le serveur
    getAccessMatrix(): Observable<Record<string, boolean>>{
        return this.http.get<Record<string, boolean>>(`${this.api}/access-matrix`);
    }
}
