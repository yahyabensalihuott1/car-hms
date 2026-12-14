import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { ApiService, errorMessage } from '../core/api.service';
import { formatDate, localIsoDate } from '../core/labels';
import { Trail, TrailUsageRow } from '../core/models';

/** Générer un rapport d'utilisation des sentiers (administrateur). */
@Component({
  selector: 'app-admin-report',
  imports: [FormsModule],
  template: `
    <div class="page">
      <h1>Rapport d'utilisation des sentiers</h1>
      <p class="lead">Nombre de randonnées, de participants confirmés et de randonnées annulées par sentier, pour une période.</p>
      <form class="card filters" (ngSubmit)="generate()">
        <div class="field"><label for="trail">Sentier</label>
          <select id="trail" name="trail" [(ngModel)]="trailId">
            <option value="">Tous les sentiers</option>
            @for (t of trails(); track t.trailId) { <option [value]="t.trailId">{{ t.name }}</option> }
          </select></div>
        <div class="field"><label for="from">Du</label><input id="from" name="from" type="date" required [(ngModel)]="from" /></div>
        <div class="field"><label for="to">Au</label><input id="to" name="to" type="date" required [(ngModel)]="to" /></div>
        <div class="field"><label>&nbsp;</label><button type="submit" [disabled]="busy()">Générer le rapport</button></div>
      </form>
      @if (error()) { <div class="alert error">{{ error() }}</div> }
      @if (rows(); as r) {
        @if (r.length === 0) { <div class="alert info">Aucune randonnée dans la période.</div> }
        @else {
          <h2>Du {{ formatDate(from) }} au {{ formatDate(to) }}</h2>
          <div class="table-wrap"><table>
            <thead><tr><th>Sentier</th><th>Randonnées</th><th>Participants</th><th>Annulées</th></tr></thead>
            <tbody>
              @for (row of r; track row.trailId) {
                <tr><td>{{ row.trailName }}</td><td>{{ row.hikeCount }}</td><td>{{ row.confirmedParticipants }}</td><td>{{ row.cancelledHikes }}</td></tr>
              }
              <tr class="total"><td>Total</td><td>{{ totals().hikes }}</td><td>{{ totals().participants }}</td><td>{{ totals().cancelled }}</td></tr>
            </tbody>
          </table></div>
        }
      }
    </div>
  `,
  styles: [`
    .filters { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 0 1rem; align-items: end; }
    tr.total td { font-weight: 800; background: var(--green-light); }
  `]
})
export class AdminReportPage implements OnInit {
  private api = inject(ApiService);
  protected trails = signal<Trail[]>([]);
  protected rows = signal<TrailUsageRow[] | null>(null);
  protected busy = signal(false);
  protected error = signal('');
  protected trailId = '';
  protected from = localIsoDate(-30);
  protected to = localIsoDate(60);
  protected formatDate = formatDate;
  protected totals = computed(() => (this.rows() ?? []).reduce(
    (t, r) => ({ hikes: t.hikes + r.hikeCount, participants: t.participants + r.confirmedParticipants, cancelled: t.cancelled + r.cancelledHikes }),
    { hikes: 0, participants: 0, cancelled: 0 }));

  async ngOnInit(): Promise<void> {
    this.trails.set(await firstValueFrom(this.api.trails()).catch(() => []));
  }

  async generate(): Promise<void> {
    this.busy.set(true);
    this.error.set('');
    try {
      this.rows.set(await firstValueFrom(this.api.trailUsageReport(this.from, this.to, this.trailId || undefined)));
    } catch (e) {
      this.rows.set(null);
      this.error.set(errorMessage(e, 'Période invalide.'));
    } finally {
      this.busy.set(false);
    }
  }
}
