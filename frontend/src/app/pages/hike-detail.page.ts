import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { ApiService, errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { DIFFICULTIES, HIKE_STATUSES, REGISTRATION_STATUSES, formatDateTime, label } from '../core/labels';
import { HikeDetails, Participant, Registration } from '../core/models';
import { TrailMapComponent } from '../map/trail-map.component';
import { ConfirmDialogComponent } from '../shared/confirm-dialog.component';

/** Détail d'une randonnée : carte, inscription (randonneur), participants et annulation (organisateur, administrateur). */
@Component({
  selector: 'app-hike-detail',
  imports: [FormsModule, RouterLink, TrailMapComponent, ConfirmDialogComponent],
  template: `
    <div class="page">
      <a routerLink="/randonnees" class="small">← Toutes les randonnées</a>
      @if (error()) { <div class="alert error">{{ error() }}</div> }
      @if (message()) { <div class="alert success">{{ message() }}</div> }

      @if (hike(); as h) {
        <div class="row head">
          <div>
            <h1>{{ h.title }}</h1>
            <div class="row">
              <span class="badge" [class]="h.status">{{ label(statuses, h.status) }}</span>
              <span class="badge" [class]="h.difficulty">{{ label(difficulties, h.difficulty) }}</span>
              @if (h.completed) { <span class="badge">Terminée</span> }
            </div>
          </div>
          <span class="spacer"></span>
          @if (canSignUp()) { <button (click)="confirmSignUp.set(true)">S'inscrire</button> }
          @if (!auth.loggedIn() && h.acceptsRegistrations) { <a class="btn" routerLink="/connexion">Se connecter pour s'inscrire</a> }
        </div>

        @if (myRegistration(); as r) {
          <div class="alert info">
            Votre inscription : <strong>{{ label(registrationStatuses, r.status) }}</strong>
            @if (r.waitlistPosition) { — position {{ r.waitlistPosition }} dans la liste d'attente }
            · <a routerLink="/mes-inscriptions">Gérer mes inscriptions</a>
          </div>
        }

        <div class="grid two">
          <div class="card">
            <dl class="facts">
              <dt>Date et heure</dt><dd>{{ formatDateTime(h.startDateTime) }}</dd>
              <dt>Durée prévue</dt><dd>{{ duration(h.expectedDurationMinutes) }}</dd>
              <dt>Sentier</dt><dd>{{ h.trailName }}</dd>
              <dt>Point de départ</dt><dd>{{ h.startingPoint }}</dd>
              <dt>Point de rencontre</dt><dd>{{ h.meetingPointChosen ? 'Choisi par l\\'organisateur (R sur la carte)' : 'Départ du sentier' }}
                <span class="muted small">{{ h.meetingPoint.latitude.toFixed(5) }}, {{ h.meetingPoint.longitude.toFixed(5) }}</span></dd>
              <dt>Organisateur</dt><dd>{{ h.organizerName }}</dd>
              <dt>Date limite</dt><dd>{{ formatDateTime(h.registrationDeadline) }}</dd>
              <dt>Places</dt><dd>{{ h.confirmedCount }} / {{ h.capacity }} confirmées · {{ h.remainingSpots }} restante(s)
                @if (h.waitlistCount) { · {{ h.waitlistCount }} en attente }</dd>
            </dl>
            @if (h.description) { <p>{{ h.description }}</p> }
          </div>
          <div class="card">
            <h3 class="maptitle">Tracé du sentier et point de rencontre</h3>
            <app-trail-map [route]="h.route" [start]="h.trailStart" [meetingPoint]="h.meetingPointChosen ? h.meetingPoint : null" />
          </div>
        </div>

        @if (canManage()) {
          <div class="card">
            <div class="row">
              <h2 class="inline">Gestion de la randonnée</h2>
              <span class="spacer"></span>
              @if (h.status !== 'CANCELLED' && !h.completed) {
                <button class="danger" (click)="confirmCancel.set(true)">Annuler la randonnée</button>
              }
              @if (auth.isAdmin()) {
                <button class="secondary" (click)="closeNow()" title="Fermer une randonnée (planificateur) — date limite atteinte">Fermer maintenant</button>
                <button class="secondary" (click)="remindNow()" title="Envoyer un rappel (planificateur) sans attendre la veille à 8 h">Envoyer les rappels</button>
              }
            </div>
            @if (h.reminderSent) { <p class="muted small">Rappel déjà envoyé.</p> }

            <h3>Participants ({{ participants().length }})</h3>
            @if (participants().length === 0) { <p class="muted">Aucune inscription active.</p> }
            @else {
              <div class="table-wrap"><table>
                <thead><tr><th>Nom</th><th>Statut</th><th>Téléphone</th><th>Personne-ressource</th></tr></thead>
                <tbody>
                  @for (p of participants(); track p.registrationId) {
                    <tr><td>{{ p.name }}<div class="muted small">{{ p.email }}</div></td>
                      <td><span class="badge" [class]="p.status">{{ label(registrationStatuses, p.status) }}</span>
                        @if (p.waitlistPosition) { <span class="small"> #{{ p.waitlistPosition }}</span> }</td>
                      <td>{{ p.phone }}</td><td>{{ p.emergencyContactName }}<div class="muted small">{{ p.emergencyContactPhone }}</div></td></tr>
                  }
                </tbody>
              </table></div>
            }

            <h3>Historique du cycle de vie</h3>
            <ul class="history">
              @for (t of h.history; track $index) {
                <li><strong>{{ t.from ? label(statuses, t.from) + ' → ' : '' }}{{ label(statuses, t.to) }}</strong>
                  · {{ formatDateTime(t.at) }} · par {{ t.actorName }} @if (t.reason) { · motif : « {{ t.reason }} » }</li>
              }
            </ul>
          </div>
        }

        @if (confirmSignUp()) {
          <app-confirm-dialog title="Confirmer l'inscription" confirmLabel="Je m'inscris" [busy]="busy()"
            (confirm)="signUp()" (cancel)="confirmSignUp.set(false)">
            <dl class="facts">
              <dt>Randonnée</dt><dd>{{ h.title }}</dd>
              <dt>Date</dt><dd>{{ formatDateTime(h.startDateTime) }}</dd>
              <dt>Sentier</dt><dd>{{ h.trailName }} ({{ label(difficulties, h.difficulty) }})</dd>
            </dl>
            @if (h.remainingSpots === 0) {
              <div class="alert warn">La randonnée est complète : vous serez placé(e) en liste d'attente et un courriel vous indiquera votre position.</div>
            } @else { <p>Une place vous sera réservée et un courriel de confirmation vous sera envoyé.</p> }
          </app-confirm-dialog>
        }

        @if (confirmCancel()) {
          <app-confirm-dialog title="Annuler la randonnée" confirmLabel="Annuler la randonnée" [danger]="true" [busy]="busy()"
            [disabled]="!reason.trim()" (confirm)="cancelHike()" (cancel)="confirmCancel.set(false)">
            <p>Toutes les inscriptions seront annulées et chaque randonneur recevra un courriel indiquant le motif.</p>
            <div class="field"><label for="reason">Motif (obligatoire)</label>
              <textarea id="reason" [(ngModel)]="reason" placeholder="ex. Orages violents annoncés"></textarea></div>
          </app-confirm-dialog>
        }
      } @else if (!error()) { <p class="muted">Chargement…</p> }
    </div>
  `,
  styles: [`
    .head { margin: .75rem 0 1rem; align-items: flex-start; }
    .maptitle { margin-top: 0; }
    h2.inline { margin: 0; }
    .history { padding-left: 1.2rem; margin: 0; } .history li { margin-bottom: .3rem; }
  `]
})
export class HikeDetailPage implements OnInit {
  private api = inject(ApiService);
  protected auth = inject(AuthService);
  readonly id = input.required<string>();

  protected hike = signal<HikeDetails | null>(null);
  protected participants = signal<Participant[]>([]);
  protected myRegistration = signal<Registration | null>(null);
  protected error = signal('');
  protected message = signal('');
  protected busy = signal(false);
  protected confirmSignUp = signal(false);
  protected confirmCancel = signal(false);
  protected reason = '';

  protected statuses = HIKE_STATUSES;
  protected difficulties = DIFFICULTIES;
  protected registrationStatuses = REGISTRATION_STATUSES;
  protected label = label;
  protected formatDateTime = formatDateTime;

  protected canManage = computed(() => {
    const h = this.hike();
    const s = this.auth.session();
    return !!h && !!s && (s.userId === h.organizerId || this.auth.isAdmin());
  });
  protected canSignUp = computed(() => {
    const h = this.hike();
    const s = this.auth.session();
    return !!h && !!s && this.auth.isHiker() && h.acceptsRegistrations && s.userId !== h.organizerId && !this.myRegistration();
  });

  async ngOnInit(): Promise<void> {
    if (!this.auth.loaded()) await this.auth.load();
    await this.reload();
  }

  async reload(): Promise<void> {
    try {
      const h = await firstValueFrom(this.api.hike(this.id()));
      this.hike.set(h);
      if (this.canManage()) this.participants.set(await firstValueFrom(this.api.participants(h.hikeId)));
      if (this.auth.isHiker()) {
        const regs = await firstValueFrom(this.api.myRegistrations());
        this.myRegistration.set(regs.find((r) => r.hikeId === h.hikeId && r.status !== 'CANCELLED') ?? null);
      }
    } catch (e) {
      this.error.set(errorMessage(e, 'Randonnée introuvable.'));
    }
  }

  async signUp(): Promise<void> {
    await this.run(async () => {
      await firstValueFrom(this.api.signUp(this.id()));
      this.confirmSignUp.set(false);
      await this.reload();
      const r = this.myRegistration();
      this.message.set(r?.status === 'WAITLISTED'
        ? `Vous êtes en liste d'attente, position ${r.waitlistPosition}. Un courriel vous a été envoyé.`
        : 'Inscription confirmée ! Un courriel de confirmation vous a été envoyé.');
    }, () => this.confirmSignUp.set(false));
  }

  async cancelHike(): Promise<void> {
    await this.run(async () => {
      await firstValueFrom(this.api.cancelHike(this.id(), this.reason.trim()));
      this.confirmCancel.set(false);
      this.message.set('La randonnée est annulée ; les randonneurs inscrits ont été avisés par courriel.');
      await this.reload();
    }, () => this.confirmCancel.set(false));
  }

  async closeNow(): Promise<void> {
    await this.run(async () => {
      await firstValueFrom(this.api.closeHike(this.id()));
      this.message.set('Randonnée fermée (transition consignée avec l\'acteur « Système »).');
      await this.reload();
    });
  }

  async remindNow(): Promise<void> {
    await this.run(async () => {
      await firstValueFrom(this.api.sendReminders(this.id()));
      this.message.set('Rappels envoyés aux randonneurs confirmés.');
      await this.reload();
    });
  }

  protected duration(minutes: number): string {
    const h = Math.floor(minutes / 60);
    const m = minutes % 60;
    return (h ? `${h} h ` : '') + (m ? `${m} min` : '');
  }

  private async run(action: () => Promise<void>, onError?: () => void): Promise<void> {
    this.busy.set(true);
    this.error.set('');
    this.message.set('');
    try {
      await action();
    } catch (e) {
      this.error.set(errorMessage(e));
      onError?.();
    } finally {
      this.busy.set(false);
    }
  }
}
