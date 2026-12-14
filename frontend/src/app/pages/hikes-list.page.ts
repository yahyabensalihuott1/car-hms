import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { DIFFICULTIES, HIKE_STATUSES, entries, formatDateTime, label } from '../core/labels';
import { HikeSummary } from '../core/models';

/** Parcourir les randonnées (public) : ouvertes et complètes, triées par date, avec filtres. */
@Component({
  selector: 'app-hikes-list',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="page">
      <h1>Randonnées</h1>
      <p class="lead">Randonnées ouvertes et complètes du club dans le parc de la Gatineau, de la plus proche à la plus lointaine.</p>

      <form class="card filters" (ngSubmit)="search()">
        <div class="field"><label for="trail">Sentier</label>
          <input id="trail" name="trail" [(ngModel)]="trailName" placeholder="ex. Lauriault" /></div>
        <div class="field"><label for="date">Date</label>
          <input id="date" name="date" type="date" [(ngModel)]="date" /></div>
        <div class="field"><label for="diff">Difficulté</label>
          <select id="diff" name="diff" [(ngModel)]="difficulty">
            <option value="">Toutes</option>
            @for (d of difficulties; track d.value) { <option [value]="d.value">{{ d.label }}</option> }
          </select></div>
        <div class="row actions">
          <button type="submit">Rechercher</button>
          <button type="button" class="secondary" (click)="reset()">Réinitialiser</button>
          @if (auth.isHiker()) {
            <label class="check"><input type="checkbox" name="mine" [(ngModel)]="myLevel" (change)="search()" /> Adaptées à mon niveau</label>
          }
        </div>
      </form>

      @if (error()) { <div class="alert error">{{ error() }}</div> }
      @if (loading()) { <p class="muted">Chargement…</p> }
      @else if (hikes().length === 0) { <div class="alert info">Aucune randonnée ne correspond à votre recherche.</div> }

      <div class="grid three list">
        @for (h of hikes(); track h.hikeId) {
          <a class="card hike" [routerLink]="['/randonnees', h.hikeId]">
            <div class="row"><span class="badge" [class]="h.status">{{ label(statuses, h.status) }}</span>
              <span class="badge" [class]="h.difficulty">{{ label(difficulties$, h.difficulty) }}</span></div>
            <h3>{{ h.title }}</h3>
            <p class="when">{{ formatDateTime(h.startDateTime) }}</p>
            <dl class="facts small">
              <dt>Sentier</dt><dd>{{ h.trailName }}</dd>
              <dt>Départ</dt><dd>{{ h.startingPoint }}</dd>
              <dt>Organisateur</dt><dd>{{ h.organizerName }}</dd>
              <dt>Places</dt><dd>{{ h.remainingSpots === 0 ? "Complète (liste d'attente)" : h.remainingSpots + ' restante(s)' }}</dd>
            </dl>
          </a>
        }
      </div>
    </div>
  `,
  styles: [`
    .filters { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 0 1rem; align-items: end; margin-bottom: 1rem; }
    .filters .actions { grid-column: 1 / -1; margin-bottom: .25rem; }
    .hike { text-decoration: none; color: inherit; transition: box-shadow .15s, border-color .15s; }
    .hike:hover { border-color: var(--green); box-shadow: 0 4px 16px rgba(31,74,54,.12); }
    .hike h3 { margin: .6rem 0 .2rem; }
    .when { margin: 0 0 .75rem; color: var(--green-dark); font-weight: 600; }
  `]
})
export class HikesListPage implements OnInit {
  private api = inject(ApiService);
  protected auth = inject(AuthService);
  protected hikes = signal<HikeSummary[]>([]);
  protected loading = signal(true);
  protected error = signal('');
  protected trailName = '';
  protected date = '';
  protected difficulty = '';
  protected myLevel = false;
  protected difficulties = entries(DIFFICULTIES);
  protected difficulties$ = DIFFICULTIES;
  protected statuses = HIKE_STATUSES;
  protected label = label;
  protected formatDateTime = formatDateTime;

  ngOnInit(): void { this.search(); }

  search(): void {
    this.loading.set(true);
    this.error.set('');
    const request = this.myLevel && this.auth.isHiker()
      ? this.api.hikesForMyLevel()
      : this.api.hikes({ trailName: this.trailName.trim(), date: this.date, difficulty: this.difficulty });
    request.subscribe({
      next: (h) => { this.hikes.set(h); this.loading.set(false); },
      error: (e) => { this.error.set(errorMessage(e)); this.loading.set(false); }
    });
  }

  reset(): void {
    this.trailName = ''; this.date = ''; this.difficulty = ''; this.myLevel = false;
    this.search();
  }
}
