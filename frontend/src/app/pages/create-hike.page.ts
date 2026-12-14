import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { ApiService, errorMessage } from '../core/api.service';
import { DIFFICULTIES, SEASONS, label } from '../core/labels';
import { GeoPoint, HikeCreate, Trail } from '../core/models';
import { TrailMapComponent } from '../map/trail-map.component';

/** Créer une randonnée (organisateur) : sentier de la CCN, informations, point de rencontre sur la carte. */
@Component({
  selector: 'app-create-hike',
  imports: [FormsModule, TrailMapComponent],
  template: `
    <div class="page">
      <h1>Créer une randonnée</h1>
      <p class="lead">Choisissez un sentier de la CCN où la randonnée est permise, puis cliquez sur la carte pour fixer le point de rencontre.</p>
      @if (error()) { <div class="alert error">{{ error() }}</div> }
      @if (loaded() && trails().length === 0) {
        <div class="alert warn">Le catalogue des sentiers est vide et la CCN est indisponible : la création est temporairement impossible.</div>
      }

      <div class="grid two">
        <form class="card" #f="ngForm" (ngSubmit)="submit()">
          <div class="field"><label for="search">Sentier</label>
            <input id="search" name="search" [(ngModel)]="query" placeholder="Rechercher un sentier…" autocomplete="off" />
            <select name="trail" size="6" required [ngModel]="trailId()" (ngModelChange)="selectTrail($event)">
              @for (t of filtered(); track t.trailId) {
                <option [value]="t.trailId">{{ t.name }} — {{ label(difficulties, t.difficulty) }} · {{ t.sector }}</option>
              }
            </select></div>
          @if (trail(); as t) {
            <p class="small trailinfo"><span class="badge" [class]="t.difficulty">{{ label(difficulties, t.difficulty) }}</span>
              Saison : {{ label(seasons, t.season) }} · Secteur : {{ t.sector }}</p>
          }
          <div class="field"><label for="title">Titre</label><input id="title" name="title" required [(ngModel)]="form.title" /></div>
          <div class="field"><label for="desc">Description</label><textarea id="desc" name="desc" [(ngModel)]="form.description"></textarea></div>
          <div class="grid two">
            <div class="field"><label for="start">Début</label><input id="start" name="start" type="datetime-local" required [(ngModel)]="form.startDateTime" /></div>
            <div class="field"><label for="dur">Durée prévue (minutes)</label><input id="dur" name="dur" type="number" min="1" required [(ngModel)]="form.expectedDurationMinutes" /></div>
            <div class="field"><label for="deadline">Date limite d'inscription</label>
              <input id="deadline" name="deadline" type="datetime-local" required [(ngModel)]="form.registrationDeadline" />
              <span class="hint">Au plus 14 jours avant le début, et au plus tard au début.</span></div>
            <div class="field"><label for="cap">Capacité</label><input id="cap" name="cap" type="number" min="1" required [(ngModel)]="form.capacity" /></div>
          </div>
          <div class="field"><label>Point de rencontre</label>
            @if (meeting(); as m) {
              <span>{{ m.latitude.toFixed(5) }}, {{ m.longitude.toFixed(5) }}
                <button type="button" class="link" (click)="meeting.set(null)">Utiliser le départ du sentier</button></span>
            } @else { <span class="muted">Départ du sentier (cliquez sur la carte pour en choisir un autre, à 10 km au plus)</span> }
          </div>
          <button type="submit" [disabled]="busy() || !f.valid || !trailId()">Créer la randonnée</button>
        </form>

        <div class="card">
          <h3 class="maptitle">{{ trail()?.name ?? 'Choisissez un sentier' }}</h3>
          <app-trail-map [route]="trail()?.route ?? []" [start]="trail()?.start ?? null" [meetingPoint]="meeting()"
            [pickable]="true" height="460px" (picked)="meeting.set($event)" />
        </div>
      </div>
    </div>
  `,
  styles: [`
    select[size] { margin-top: .4rem; }
    .trailinfo { display: flex; gap: .5rem; align-items: center; margin-top: -.4rem; }
    .maptitle { margin-top: 0; }
  `]
})
export class CreateHikePage implements OnInit {
  private api = inject(ApiService);
  private router = inject(Router);
  protected trails = signal<Trail[]>([]);
  protected loaded = signal(false);
  protected trailId = signal('');
  protected meeting = signal<GeoPoint | null>(null);
  protected busy = signal(false);
  protected error = signal('');
  protected queryValue = signal('');
  protected difficulties = DIFFICULTIES;
  protected seasons = SEASONS;
  protected label = label;
  protected form = {
    title: '', description: '', startDateTime: this.defaultStart(), expectedDurationMinutes: 180,
    registrationDeadline: '', capacity: 12
  };

  protected get query(): string { return this.queryValue(); }
  protected set query(v: string) { this.queryValue.set(v); }

  protected trail = computed(() => this.trails().find((t) => t.trailId === this.trailId()) ?? null);
  protected filtered = computed(() => {
    const q = this.queryValue().trim().toLowerCase();
    return this.trails().filter((t) => !q || t.name.toLowerCase().includes(q) || t.sector.toLowerCase().includes(q));
  });

  async ngOnInit(): Promise<void> {
    try {
      // Étape 2 : seuls les sentiers où la randonnée est permise sont proposés.
      this.trails.set((await firstValueFrom(this.api.trails())).filter((t) => t.hikingAllowed));
    } catch (e) {
      this.error.set(errorMessage(e));
    } finally {
      this.loaded.set(true);
    }
    this.form.registrationDeadline = this.shift(this.form.startDateTime, -2);
  }

  selectTrail(id: string): void {
    this.trailId.set(id);
    this.meeting.set(null);
  }

  async submit(): Promise<void> {
    this.busy.set(true);
    this.error.set('');
    const m = this.meeting();
    const body: HikeCreate = {
      trailId: this.trailId(), title: this.form.title.trim(), description: this.form.description.trim(),
      startDateTime: this.form.startDateTime, expectedDurationMinutes: Number(this.form.expectedDurationMinutes),
      registrationDeadline: this.form.registrationDeadline, capacity: Number(this.form.capacity),
      meetingPointLatitude: m?.latitude ?? null, meetingPointLongitude: m?.longitude ?? null
    };
    try {
      const { id } = await firstValueFrom(this.api.createHike(body));
      await this.router.navigate(['/randonnees', id]);
    } catch (e) {
      this.error.set(errorMessage(e, 'Création refusée.'));
      window.scrollTo({ top: 0, behavior: 'smooth' });
    } finally {
      this.busy.set(false);
    }
  }

  private defaultStart(): string {
    const d = new Date();
    d.setDate(d.getDate() + 10);
    return this.local(d, '09:00');
  }

  private shift(value: string, days: number): string {
    const d = new Date(value);
    d.setDate(d.getDate() + days);
    return this.local(d, '18:00');
  }

  private local(d: Date, time: string): string {
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${time}`;
  }
}
