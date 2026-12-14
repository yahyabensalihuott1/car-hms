import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { ApiService, errorMessage } from '../core/api.service';
import { DIFFICULTIES, MEMBERSHIP_STATUSES, SKILL_LEVELS, entries, formatDate, label, localIsoDate } from '../core/labels';
import { HikerProfile } from '../core/models';

/** Mettre à jour un randonneur (administrateur) : adhésion, niveau, certification de chef de randonnée. */
@Component({
  selector: 'app-admin-hikers',
  imports: [FormsModule],
  template: `
    <div class="page">
      <h1>Randonneurs</h1>
      <p class="lead">Recherchez un randonneur, puis modifiez son adhésion, son niveau ou enregistrez sa certification.</p>
      @if (error()) { <div class="alert error">{{ error() }}</div> }
      @if (message()) { <div class="alert success">{{ message() }}</div> }
      <div class="grid two">
        <div class="card">
          <input placeholder="Rechercher par nom ou courriel…" [ngModel]="query()" (ngModelChange)="query.set($event)" />
          <div class="table-wrap list"><table>
            <thead><tr><th>Nom</th><th>Adhésion</th><th>Niveau</th></tr></thead>
            <tbody>
              @for (h of filtered(); track h.hikerId) {
                <tr [class.selected]="h.hikerId === selected()?.hikerId" (click)="select(h)">
                  <td>{{ h.firstName }} {{ h.lastName }}<div class="muted small">{{ h.email }}</div></td>
                  <td><span class="badge" [class]="h.membershipStatus">{{ label(memberships, h.membershipStatus) }}</span></td>
                  <td>{{ label(levels, h.skillLevel) }} @if (h.certification) { <span class="badge">Organisateur</span> }</td>
                </tr>
              }
            </tbody>
          </table></div>
        </div>

        @if (selected(); as h) {
          <div>
            <div class="card">
              <h2 class="top">{{ h.firstName }} {{ h.lastName }}</h2>
              <dl class="facts small">
                <dt>Courriel</dt><dd>{{ h.email }}</dd><dt>Téléphone</dt><dd>{{ h.phone }}</dd>
                <dt>Naissance</dt><dd>{{ formatDate(h.dateOfBirth) }}</dd>
                <dt>Urgence</dt><dd>{{ h.emergencyContact.name }} · {{ h.emergencyContact.phone }}</dd>
                @if (h.guardianName) { <dt>Tuteur légal</dt><dd>{{ h.guardianName }}</dd> }
                @if (h.certification; as c) { <dt>Certification</dt><dd>{{ c.certificateNumber }} · {{ label(difficulties, c.organizerLevel) }} · {{ formatDate(c.issueDate) }} → {{ formatDate(c.expiryDate) }}</dd> }
              </dl>
              <h3>Adhésion et niveau</h3>
              <div class="row">
                <select [(ngModel)]="status">@for (s of membershipList; track s.value) { <option [value]="s.value">{{ s.label }}</option> }</select>
                <select [(ngModel)]="level">@for (s of levelList; track s.value) { <option [value]="s.value">{{ s.label }}</option> }</select>
                <button (click)="saveAdmin(h)" [disabled]="busy()">Enregistrer</button>
              </div>
            </div>
            <form class="card" #cf="ngForm" (ngSubmit)="certify(h)">
              <h3 class="top">Certification de chef de randonnée</h3>
              <div class="grid two">
                <div class="field"><label for="num">Numéro du certificat</label><input id="num" name="num" required [(ngModel)]="cert.certificateNumber" /></div>
                <div class="field"><label for="lvl">Niveau d'organisateur</label>
                  <select id="lvl" name="lvl" [(ngModel)]="cert.organizerLevel">@for (d of difficultyList; track d.value) { <option [value]="d.value">{{ d.label }}</option> }</select></div>
                <div class="field"><label for="issue">Délivré le</label><input id="issue" name="issue" type="date" required [(ngModel)]="cert.issueDate" /></div>
                <div class="field"><label for="exp">Expire le</label><input id="exp" name="exp" type="date" required [(ngModel)]="cert.expiryDate" /></div>
              </div>
              <button type="submit" [disabled]="busy() || !cf.valid">Enregistrer la certification</button>
            </form>
          </div>
        } @else { <div class="card muted">Sélectionnez un randonneur dans la liste.</div> }
      </div>
    </div>
  `,
  styles: [`
    .list { max-height: 560px; overflow-y: auto; margin-top: .75rem; }
    tbody tr { cursor: pointer; } tbody tr:hover, tr.selected { background: var(--green-light); }
    input { width: 100%; } h2.top, h3.top { margin-top: 0; }
  `]
})
export class AdminHikersPage implements OnInit {
  private api = inject(ApiService);
  protected hikers = signal<HikerProfile[]>([]);
  protected selected = signal<HikerProfile | null>(null);
  protected query = signal('');
  protected busy = signal(false);
  protected error = signal('');
  protected message = signal('');
  protected status = '';
  protected level = '';
  protected cert = { certificateNumber: '', issueDate: '', expiryDate: '', organizerLevel: 'DIFFICULT' };
  protected memberships = MEMBERSHIP_STATUSES;
  protected levels = SKILL_LEVELS;
  protected difficulties = DIFFICULTIES;
  protected membershipList = entries(MEMBERSHIP_STATUSES);
  protected levelList = entries(SKILL_LEVELS);
  protected difficultyList = entries(DIFFICULTIES);
  protected label = label;
  protected formatDate = formatDate;

  protected filtered = computed(() => {
    const q = this.query().trim().toLowerCase();
    return this.hikers().filter((h) => !q || `${h.firstName} ${h.lastName} ${h.email}`.toLowerCase().includes(q));
  });

  ngOnInit(): void { this.load(); }

  async load(keep?: string): Promise<void> {
    try {
      this.hikers.set(await firstValueFrom(this.api.hikers()));
      const again = this.hikers().find((h) => h.hikerId === keep);
      if (again) this.select(again);
    } catch (e) {
      this.error.set(errorMessage(e));
    }
  }

  select(h: HikerProfile): void {
    this.selected.set(h);
    this.status = h.membershipStatus;
    this.level = h.skillLevel;
    const today = localIsoDate();
    const inTwoYears = localIsoDate(730);
    this.cert = h.certification ? { ...h.certification } : { certificateNumber: '', issueDate: today, expiryDate: inTwoYears, organizerLevel: 'DIFFICULT' };
  }

  async saveAdmin(h: HikerProfile): Promise<void> {
    await this.run(() => firstValueFrom(this.api.updateHiker(h.hikerId, { membershipStatus: this.status, skillLevel: this.level })), 'Adhésion et niveau mis à jour.', h);
  }

  async certify(h: HikerProfile): Promise<void> {
    await this.run(() => firstValueFrom(this.api.recordCertification(h.hikerId, this.cert)),
      `Certification enregistrée : ${h.firstName} est maintenant organisateur de randonnée (reconnexion nécessaire pour son nouveau rôle).`, h);
  }

  private async run(action: () => Promise<unknown>, success: string, h: HikerProfile): Promise<void> {
    this.busy.set(true);
    this.error.set('');
    this.message.set('');
    try {
      await action();
      this.message.set(success);
      await this.load(h.hikerId);
    } catch (e) {
      this.error.set(errorMessage(e, 'Mise à jour refusée.'));
    } finally {
      this.busy.set(false);
    }
  }
}
