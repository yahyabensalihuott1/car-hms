import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { ApiService, errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { DIFFICULTIES, MEMBERSHIP_STATUSES, SKILL_LEVELS, formatDate, label } from '../core/labels';
import { HikerProfile, ProfileUpdate } from '../core/models';

/** Mettre à jour son profil (le niveau et l'adhésion ne sont modifiables que par un administrateur). */
@Component({
  selector: 'app-profile',
  imports: [FormsModule],
  template: `
    <div class="page narrow">
      <h1>Mon profil</h1>
      @if (error()) { <div class="alert error">{{ error() }}</div> }
      @if (message()) { <div class="alert success">{{ message() }}</div> }
      @if (profile(); as p) {
        <div class="card">
          <dl class="facts">
            <dt>Courriel</dt><dd>{{ p.email }}</dd>
            <dt>Adhésion</dt><dd><span class="badge" [class]="p.membershipStatus">{{ label(memberships, p.membershipStatus) }}</span></dd>
            <dt>Niveau</dt><dd>{{ label(levels, p.skillLevel) }}</dd>
            @if (p.certification; as c) {
              <dt>Certification</dt><dd>{{ c.certificateNumber }} · organisateur {{ label(difficulties, c.organizerLevel).toLowerCase() }} · valide jusqu'au {{ formatDate(c.expiryDate) }}</dd>
            }
          </dl>
          <p class="hint">Le niveau et l'adhésion sont gérés par les administrateurs du club.</p>
        </div>
        <form class="card" #f="ngForm" (ngSubmit)="save()">
          <div class="grid two">
            <div class="field"><label for="fn">Prénom</label><input id="fn" name="fn" required [(ngModel)]="form.firstName" /></div>
            <div class="field"><label for="ln">Nom</label><input id="ln" name="ln" required [(ngModel)]="form.lastName" /></div>
          </div>
          <div class="field"><label for="tel">Téléphone</label><input id="tel" name="tel" required [(ngModel)]="form.phone" /></div>
          <fieldset><legend>Adresse</legend>
            <div class="field"><label for="st">Rue</label><input id="st" name="st" required [(ngModel)]="form.address.street" /></div>
            <div class="grid three">
              <div class="field"><label for="city">Ville</label><input id="city" name="city" required [(ngModel)]="form.address.city" /></div>
              <div class="field"><label for="prov">Province</label><input id="prov" name="prov" required [(ngModel)]="form.address.province" /></div>
              <div class="field"><label for="pc">Code postal</label><input id="pc" name="pc" required [(ngModel)]="form.address.postalCode" /></div>
            </div>
          </fieldset>
          <fieldset><legend>Personne-ressource en cas d'urgence</legend>
            <div class="grid two">
              <div class="field"><label for="ecn">Nom</label><input id="ecn" name="ecn" required [(ngModel)]="form.emergencyContact.name" /></div>
              <div class="field"><label for="ecp">Téléphone</label><input id="ecp" name="ecp" required [(ngModel)]="form.emergencyContact.phone" /></div>
            </div>
          </fieldset>
          <div class="field"><label for="pw">Nouveau mot de passe <span class="hint">(laisser vide pour le garder)</span></label>
            <input id="pw" name="pw" type="password" autocomplete="new-password" [(ngModel)]="password" /></div>
          <button type="submit" [disabled]="busy() || !f.valid">Enregistrer</button>
        </form>
      }
    </div>
  `,
  styles: [`.narrow { max-width: 760px; }`]
})
export class ProfilePage implements OnInit {
  private api = inject(ApiService);
  private auth = inject(AuthService);
  protected profile = signal<HikerProfile | null>(null);
  protected busy = signal(false);
  protected error = signal('');
  protected message = signal('');
  protected password = '';
  protected form: ProfileUpdate = {
    firstName: '', lastName: '', phone: '', address: { street: '', city: '', province: '', postalCode: '' },
    emergencyContact: { name: '', phone: '' }, newPassword: null
  };
  protected memberships = MEMBERSHIP_STATUSES;
  protected levels = SKILL_LEVELS;
  protected difficulties = DIFFICULTIES;
  protected label = label;
  protected formatDate = formatDate;

  async ngOnInit(): Promise<void> {
    try {
      const p = await firstValueFrom(this.api.myProfile());
      this.profile.set(p);
      this.form = {
        firstName: p.firstName, lastName: p.lastName, phone: p.phone, address: { ...p.address },
        emergencyContact: { ...p.emergencyContact }, newPassword: null
      };
    } catch (e) {
      this.error.set(errorMessage(e));
    }
  }

  async save(): Promise<void> {
    this.busy.set(true);
    this.error.set('');
    this.message.set('');
    try {
      await firstValueFrom(this.api.updateMyProfile({ ...this.form, newPassword: this.password || null }));
      this.password = '';
      this.message.set('Profil mis à jour.');
      await this.auth.load();
    } catch (e) {
      this.error.set(errorMessage(e, 'Mise à jour refusée.'));
    } finally {
      this.busy.set(false);
    }
  }
}
