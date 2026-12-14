import { Routes } from '@angular/router';
import { roleGuard } from './core/auth.service';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'randonnees' },
  // Public : seule la consultation des randonnées ouvertes est permise sans connexion.
  { path: 'randonnees', loadComponent: () => import('./pages/hikes-list.page').then((m) => m.HikesListPage), title: 'Randonnées · Cairn' },
  { path: 'randonnees/:id', loadComponent: () => import('./pages/hike-detail.page').then((m) => m.HikeDetailPage), title: 'Randonnée · Cairn' },
  { path: 'connexion', loadComponent: () => import('./pages/login.page').then((m) => m.LoginPage), title: 'Connexion · Cairn' },
  { path: 'inscription-membre', loadComponent: () => import('./pages/register.page').then((m) => m.RegisterPage), title: "S'enregistrer · Cairn" },
  // Randonneur
  { path: 'mes-inscriptions', canActivate: [roleGuard('HIKER')], loadComponent: () => import('./pages/my-registrations.page').then((m) => m.MyRegistrationsPage), title: 'Mes inscriptions · Cairn' },
  { path: 'profil', canActivate: [roleGuard('HIKER')], loadComponent: () => import('./pages/profile.page').then((m) => m.ProfilePage), title: 'Mon profil · Cairn' },
  // Organisateur
  { path: 'organisateur/randonnees', canActivate: [roleGuard('ORGANIZER')], loadComponent: () => import('./pages/organizer-hikes.page').then((m) => m.OrganizerHikesPage), title: 'Mes randonnées · Cairn' },
  { path: 'organisateur/nouvelle', canActivate: [roleGuard('ORGANIZER')], loadComponent: () => import('./pages/create-hike.page').then((m) => m.CreateHikePage), title: 'Créer une randonnée · Cairn' },
  // Administrateur
  { path: 'admin/randonneurs', canActivate: [roleGuard('ADMINISTRATOR')], loadComponent: () => import('./pages/admin-hikers.page').then((m) => m.AdminHikersPage), title: 'Randonneurs · Cairn' },
  { path: 'admin/rapport', canActivate: [roleGuard('ADMINISTRATOR')], loadComponent: () => import('./pages/admin-report.page').then((m) => m.AdminReportPage), title: 'Rapport · Cairn' },
  { path: 'admin/outils', canActivate: [roleGuard('ADMINISTRATOR')], loadComponent: () => import('./pages/admin-tools.page').then((m) => m.AdminToolsPage), title: 'Outils · Cairn' },
  { path: '**', redirectTo: 'randonnees' }
];
