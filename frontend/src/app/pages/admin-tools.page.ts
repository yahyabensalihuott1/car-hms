import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { ApiService, errorMessage } from '../core/api.service';
import { formatDateTime } from '../core/labels';
import { InvitationCode } from '../core/models';

type Task = 'close-due-hikes' | 'send-due-reminders' | 'retry-emails' | 'synchronize-trails';

/** Outils d'administration : déclencher le planificateur sans attendre, codes d'invitation, sentiers de la CCN. */
@Component({
  selector: 'app-admin-tools',
  imports: [FormsModule],
  template: `
    <div class="page">
      <h1>Outils d'administration</h1>
      @if (error()) { <div class="alert error">{{ error() }}</div> }
      @if (message()) { <div class="alert success">{{ message() }}</div> }

      <div class="grid two">
        <div class="card">
          <h2 class="top">Planificateur</h2>
          <p class="small muted">Ces tâches s'exécutent automatiquement (fermeture : chaque minute ; rappels : chaque jour à 8 h pour les
            randonnées du lendemain). Les boutons les déclenchent immédiatement, pour les tests et la démonstration.</p>
          <div class="tasks">
            <button (click)="run('close-due-hikes')">Fermer les randonnées dont la date limite est atteinte</button>
            <button (click)="run('send-due-reminders')">Envoyer les rappels des randonnées de demain</button>
            <button class="secondary" (click)="run('retry-emails')">Réessayer les courriels en attente</button>
            <button class="secondary" (click)="run('synchronize-trails')">Synchroniser les sentiers de la CCN</button>
          </div>
          <p class="small muted">Pour une randonnée précise, utilisez « Fermer maintenant » ou « Envoyer les rappels » sur sa page.
            Les courriels envoyés sont visibles dans Mailpit : <a href="http://localhost:8025" target="_blank" rel="noopener">http://localhost:8025</a>.</p>
        </div>

        <div class="card">
          <h2 class="top">Codes d'invitation</h2>
          <form class="row" (ngSubmit)="issue()">
            <input name="code" [(ngModel)]="code" placeholder="Code (vide = généré)" />
            <button type="submit">Ajouter</button>
          </form>
          <div class="table-wrap codes"><table>
            <thead><tr><th>Code</th><th>État</th></tr></thead>
            <tbody>
              @for (c of codes(); track c.code) {
                <tr><td><code>{{ c.code }}</code></td>
                  <td>@if (c.used) { <span class="badge CANCELLED">Utilisé</span> <span class="small muted">{{ formatDateTime(c.usedAt) }}</span> }
                    @else { <span class="badge OPEN">Disponible</span> }</td></tr>
              }
            </tbody>
          </table></div>
        </div>
      </div>
    </div>
  `,
  styles: [`
    h2.top { margin-top: 0; }
    .tasks { display: flex; flex-direction: column; gap: .5rem; margin: 1rem 0; }
    .codes { max-height: 380px; overflow-y: auto; margin-top: .75rem; }
    form.row input { flex: 1; }
  `]
})
export class AdminToolsPage implements OnInit {
  private api = inject(ApiService);
  protected codes = signal<InvitationCode[]>([]);
  protected error = signal('');
  protected message = signal('');
  protected code = '';
  protected formatDateTime = formatDateTime;

  private readonly results: Record<Task, (n: number) => string> = {
    'close-due-hikes': (n) => `${n} randonnée(s) fermée(s).`,
    'send-due-reminders': (n) => `Rappels envoyés pour ${n} randonnée(s) de demain.`,
    'retry-emails': (n) => `${n} courriel(s) en attente envoyé(s).`,
    'synchronize-trails': (n) => (n < 0 ? 'La CCN est indisponible : la copie locale des sentiers est conservée.' : `${n} sentier(s) synchronisé(s) avec la CCN.`)
  };

  ngOnInit(): void { this.loadCodes(); }

  loadCodes(): void {
    this.api.invitationCodes().subscribe({ next: (c) => this.codes.set(c), error: (e) => this.error.set(errorMessage(e)) });
  }

  async run(task: Task): Promise<void> {
    this.error.set('');
    this.message.set('');
    try {
      const r = await firstValueFrom(this.api.runTask(task));
      this.message.set(this.results[task](r.processed));
    } catch (e) {
      this.error.set(errorMessage(e));
    }
  }

  async issue(): Promise<void> {
    this.error.set('');
    try {
      const r = await firstValueFrom(this.api.issueInvitationCode(this.code.trim() || null));
      this.message.set(`Code ${r.code} ajouté.`);
      this.code = '';
      this.loadCodes();
    } catch (e) {
      this.error.set(errorMessage(e, 'Code refusé.'));
    }
  }
}
