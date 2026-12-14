import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { ApiService, errorMessage } from '../core/api.service';
import { HIKE_STATUSES, REGISTRATION_STATUSES, formatDateTime, label } from '../core/labels';
import { Registration } from '../core/models';
import { ConfirmDialogComponent } from '../shared/confirm-dialog.component';

/** Mes inscriptions et Annuler une inscription. */
@Component({
  selector: 'app-my-registrations',
  imports: [RouterLink, ConfirmDialogComponent],
  template: `
    <div class="page">
      <h1>Mes inscriptions</h1>
      <p class="lead">Une inscription peut être annulée jusqu'à la date limite d'inscription de la randonnée.</p>
      @if (error()) { <div class="alert error">{{ error() }}</div> }
      @if (message()) { <div class="alert success">{{ message() }}</div> }
      @if (registrations().length === 0) { <div class="alert info">Aucune inscription. <a routerLink="/randonnees">Parcourir les randonnées</a></div> }
      @else {
        <div class="table-wrap"><table>
          <thead><tr><th>Randonnée</th><th>Date</th><th>Inscription</th><th>Randonnée</th><th></th></tr></thead>
          <tbody>
            @for (r of registrations(); track r.registrationId) {
              <tr>
                <td><a [routerLink]="['/randonnees', r.hikeId]">{{ r.hikeTitle }}</a><div class="muted small">{{ r.trailName }}</div></td>
                <td>{{ formatDateTime(r.hikeStart) }}</td>
                <td><span class="badge" [class]="r.status">{{ label(registrationStatuses, r.status) }}</span>
                  @if (r.waitlistPosition) { <div class="small">Position {{ r.waitlistPosition }}</div> }</td>
                <td><span class="badge" [class]="r.hikeStatus">{{ label(hikeStatuses, r.hikeStatus) }}</span></td>
                <td>@if (r.cancellable) { <button class="secondary" (click)="toCancel.set(r)">Annuler</button> }</td>
              </tr>
            }
          </tbody>
        </table></div>
      }
      @if (toCancel(); as r) {
        <app-confirm-dialog title="Annuler l'inscription" confirmLabel="Annuler mon inscription" [danger]="true" [busy]="busy()"
          (confirm)="cancel(r)" (cancel)="toCancel.set(null)">
          <p>Annuler votre inscription à « {{ r.hikeTitle }} » ({{ formatDateTime(r.hikeStart) }}) ?</p>
          @if (r.status === 'CONFIRMED') { <p class="small muted">Votre place sera offerte à la première personne en liste d'attente.</p> }
        </app-confirm-dialog>
      }
    </div>
  `
})
export class MyRegistrationsPage implements OnInit {
  private api = inject(ApiService);
  protected registrations = signal<Registration[]>([]);
  protected toCancel = signal<Registration | null>(null);
  protected busy = signal(false);
  protected error = signal('');
  protected message = signal('');
  protected registrationStatuses = REGISTRATION_STATUSES;
  protected hikeStatuses = HIKE_STATUSES;
  protected label = label;
  protected formatDateTime = formatDateTime;

  ngOnInit(): void { this.load(); }

  load(): void {
    this.api.myRegistrations().subscribe({ next: (r) => this.registrations.set(r), error: (e) => this.error.set(errorMessage(e)) });
  }

  async cancel(r: Registration): Promise<void> {
    this.busy.set(true);
    this.error.set('');
    try {
      await firstValueFrom(this.api.cancelRegistration(r.registrationId));
      this.message.set(`Inscription à « ${r.hikeTitle} » annulée.`);
      this.load();
    } catch (e) {
      this.error.set(errorMessage(e));
    } finally {
      this.busy.set(false);
      this.toCancel.set(null);
    }
  }
}
