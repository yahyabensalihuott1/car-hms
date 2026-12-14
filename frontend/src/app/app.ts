import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';

/** Gabarit : en-tête avec la navigation selon le rôle, contenu, pied de page. */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <header class="top">
      <div class="inner">
        <a routerLink="/randonnees" class="brand"><span class="logo">▲</span> Club Cairn <small>CAR-HMS</small></a>
        <nav>
          <a routerLink="/randonnees" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">Randonnées</a>
          @if (auth.isHiker()) {
            <a routerLink="/mes-inscriptions" routerLinkActive="active">Mes inscriptions</a>
            <a routerLink="/profil" routerLinkActive="active">Mon profil</a>
          }
          @if (auth.isOrganizer()) {
            <a routerLink="/organisateur/randonnees" routerLinkActive="active">Mes randonnées</a>
            <a routerLink="/organisateur/nouvelle" routerLinkActive="active">Créer une randonnée</a>
          }
          @if (auth.isAdmin()) {
            <a routerLink="/admin/randonneurs" routerLinkActive="active">Randonneurs</a>
            <a routerLink="/admin/rapport" routerLinkActive="active">Rapport</a>
            <a routerLink="/admin/outils" routerLinkActive="active">Outils</a>
          }
        </nav>
        <div class="user">
          @if (auth.session(); as s) {
            <span class="who" [title]="s.email">{{ s.displayName }}</span>
            <button class="secondary" (click)="auth.logout()">Se déconnecter</button>
          } @else if (auth.loaded()) {
            <a class="btn secondary" routerLink="/inscription-membre">S'enregistrer</a>
            <a class="btn" routerLink="/connexion">Se connecter</a>
          }
        </div>
      </div>
    </header>
    <main><router-outlet /></main>
    <footer>Club de randonnée Cairn · Données des sentiers : Commission de la capitale nationale · Cartes © OpenStreetMap</footer>
  `,
  styles: [`
    .top { background: var(--green-dark); color: #fff; }
    .inner { max-width: 1100px; margin: 0 auto; padding: .7rem 1rem; display: flex; align-items: center; gap: 1rem; flex-wrap: wrap; }
    .brand { color: #fff; text-decoration: none; font-weight: 800; font-size: 1.1rem; display: flex; align-items: center; gap: .4rem; }
    .brand small { font-weight: 500; opacity: .7; font-size: .75rem; }
    .logo { color: #a7d7b8; }
    nav { display: flex; gap: .25rem; flex-wrap: wrap; flex: 1; }
    nav a { color: #d7ebe0; text-decoration: none; padding: .4rem .6rem; border-radius: 6px; font-weight: 600; font-size: .92rem; }
    nav a:hover, nav a.active { background: rgba(255,255,255,.12); color: #fff; }
    .user { display: flex; gap: .5rem; align-items: center; }
    .who { font-weight: 600; font-size: .9rem; }
    .user .btn.secondary, .user button.secondary { background: transparent; color: #fff; border-color: rgba(255,255,255,.5); padding: .4rem .8rem; }
    .user .btn:not(.secondary) { background: #fff; color: var(--green-dark); border-color: #fff; padding: .4rem .8rem; }
    footer { text-align: center; color: var(--muted); font-size: .8rem; padding: 1.5rem 1rem 2rem; }
  `]
})
export class App {
  protected auth = inject(AuthService);

  constructor() {
    this.auth.load();
  }
}
