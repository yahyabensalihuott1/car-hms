import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { DIFFICULTIES, HIKE_STATUSES, formatDateTime, label } from '../core/labels';
import { HikeSummary } from '../core/models';

/** Randonnées de l'organisateur connecté (tous statuts). */
@Component({
  selector: 'app-organizer-hikes',
  imports: [RouterLink],
  template: `
    <div class="page">
      <div class="row"><h1>Mes randonnées</h1><span class="spacer"></span>
        <a class="btn" routerLink="/organisateur/nouvelle">Créer une randonnée</a></div>
      <p class="lead">Ouvrez une randonnée pour voir ses participants, son historique ou l'annuler.</p>
      @if (error()) { <div class="alert error">{{ error() }}</div> }
      @if (hikes().length === 0) { <div class="alert info">Vous n'avez encore créé aucune randonnée.</div> }
      @else {
        <div class="table-wrap"><table>
          <thead><tr><th>Randonnée</th><th>Date</th><th>Sentier</th><th>Statut</th><th>Places restantes</th></tr></thead>
          <tbody>
            @for (h of hikes(); track h.hikeId) {
              <tr>
                <td><a [routerLink]="['/randonnees', h.hikeId]">{{ h.title }}</a></td>
                <td>{{ formatDateTime(h.startDateTime) }}</td>
                <td>{{ h.trailName }} <span class="badge" [class]="h.difficulty">{{ label(difficulties, h.difficulty) }}</span></td>
                <td><span class="badge" [class]="h.status">{{ label(statuses, h.status) }}</span></td>
                <td>{{ h.remainingSpots }}</td>
              </tr>
            }
          </tbody>
        </table></div>
      }
    </div>
  `
})
export class OrganizerHikesPage implements OnInit {
  private api = inject(ApiService);
  protected hikes = signal<HikeSummary[]>([]);
  protected error = signal('');
  protected statuses = HIKE_STATUSES;
  protected difficulties = DIFFICULTIES;
  protected label = label;
  protected formatDateTime = formatDateTime;

  ngOnInit(): void {
    this.api.myOrganizedHikes().subscribe({ next: (h) => this.hikes.set(h), error: (e) => this.error.set(errorMessage(e)) });
  }
}
