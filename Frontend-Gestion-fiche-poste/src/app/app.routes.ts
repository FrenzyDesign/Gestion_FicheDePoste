import { RouterModule, Routes } from '@angular/router';
import { AuthGuard } from './guards/auth.guard';
import { LoginComponent } from './pages/login/login.component';
import { NgModule } from '@angular/core';
import { NotFoundComponent } from './pages/not-found/not-found.component';
 
export const routes: Routes = [
    //Page par défaut → Login
    {path: '', redirectTo: 'login', pathMatch: 'full'},

    //Page de connexion
    {path: 'login', component: LoginComponent},

    //Dashboard
    {
        path: 'dashboard',
        canActivate: [AuthGuard],
        //Lazy loading
        loadChildren: () =>
            import('./pages/dashboard/dashboard.routes').then(m => m.dashboardRoutes)
    },

    //Toute autre route → Login
    { path: '**', component: NotFoundComponent}
 ];
 @NgModule({
    imports: [
        RouterModule.forRoot(routes) //Enregistrement des routes
],
    exports: [
        RouterModule //Export pour toute l'application
    ]
})
export class AppRoutes {}