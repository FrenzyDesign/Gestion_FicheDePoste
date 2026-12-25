import { Injectable } from "@angular/core";
import { environment } from "../../environments/environment";
import { Observable } from "rxjs";
import { FichePoste, FicheSearchCriteria, VersionComparison, VersionHistorique } from "../models/fiche.model";
import { HttpClient } from "@angular/common/http";

@Injectable({
    providedIn: 'root'
})
export class FicheService {
    //Lien de l'API
    private api = `${environment.apiUrl}/api/fiches`;

    constructor(private http: HttpClient){}

    getAllFiches():Observable<FichePoste[]>{
        return this.http.get<FichePoste[]>(this.api);
    }
    
    getFicheById(id: number):Observable<FichePoste>{
        return this.http.get<FichePoste>(`${this.api}/${id}`);
    }
    
    createFiche(data: Partial<FichePoste>):Observable<FichePoste>{
        return this.http.post<FichePoste>(this.api, data);
    }
    
    //versionLue : version ouverte par l'utilisateur ; le serveur refuse si un collègue l'a modifiée entre-temps
    updateFiche(id:number, data: Partial<FichePoste>, versionLue?: number):Observable<FichePoste>{
        const options = versionLue != null ? { params: { version: versionLue } } : {};
        return this.http.put<FichePoste>(`${this.api}/${id}`, data, options);
    }

    soumettreFiche(id:number):Observable<FichePoste>{
        return this.http.put<FichePoste>(`${this.api}/${id}/submit`, {});
    }

    validerFiche(id:number):Observable<FichePoste>{
        return this.http.put<FichePoste>(`${this.api}/${id}/validate`, {});
    }

    approuverFiche(id:number):Observable<FichePoste>{
        return this.http.put<FichePoste>(`${this.api}/${id}/approve`, {});
    }
    
    refuserFiche(id:number, motif:string):Observable<FichePoste>{
        return this.http.put<FichePoste>(`${this.api}/${id}/reject`, { motif });
    }

    archiverFiche(id:number):Observable<FichePoste>{
        return this.http.put<FichePoste>(`${this.api}/${id}/archive`, {});
    }
    
    deleteFiche(id:number):Observable<void>{
        return this.http.delete<void>(`${this.api}/${id}`);
    }
    
    searchFiches(criteria: Partial<FicheSearchCriteria>):Observable<FichePoste[]>{
        return this.http.post<FichePoste[]>(`${this.api}/search`, criteria);
    }

    //Versions : historique complet (plus récente d'abord) et comparaison de deux versions
    getVersions(id:number):Observable<VersionHistorique[]>{
        return this.http.get<VersionHistorique[]>(`${this.api}/${id}/versions`);
    }

    compareVersions(id:number, v1:number, v2:number):Observable<VersionComparison>{
        return this.http.get<VersionComparison>(`${this.api}/${id}/versions/compare`, { params: { v1, v2 } });
    }

    exportPdfSelected(ids: number[]): Observable<Blob> {
        return this.http.post(`${environment.apiUrl}/api/export/fiche/pdf/selected`, ids, {responseType: 'blob'});
    }
    
    exportPdfAll(): Observable<Blob> {
        return this.http.get(`${environment.apiUrl}/api/export/fiche/pdf/all`, {responseType: 'blob'});
    }
    
    exportExcel(): Observable<Blob> {
        return this.http.get(`${environment.apiUrl}/api/export/fiche/excel`, {responseType: 'blob'});
    }

    //Export Excel des seules fiches qui répondent aux critères (ex. : { statut: 'Validée' })
    exportExcelFiltre(criteria: Partial<FicheSearchCriteria>): Observable<Blob> {
        return this.http.post(`${environment.apiUrl}/api/export/fiche/excel/search`, criteria, {responseType: 'blob'});
    }

    
}