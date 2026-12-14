import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { ApiService, errorMessage } from '../core/api.service';
import { SKILL_LEVELS, entries } from '../core/labels';
import { HikerRegistration } from '../core/models';

/** Enregistrer un randonneur (visiteur avec un code d'invitation). */
@Component({
  selector: 'app-register',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="page narrow">
      <h1>S'enregistrer</h1>
      <p class="lead">Réservé aux membres du club qui ont reçu un code d'invitation des administrateurs.</p>
      @if (error()) { <div class="alert error">{{ error() }}</div> }
      @if (done()) {
        <div class="alert success">Votre compte est créé avec une adhésion active. <a routerLink="/connexion">Connectez-vous</a> pour vous inscrire aux randonnées.</div>
      } @else {
        <form class="card" #f="ngForm" (ngSubmit)="submit()">
          <div class="field"><label for="code">Code d'invitation</label>
            <input id="code" name="code" required [(ngModel)]="r.invitationCode" placeholder="CAIRN-2026-0005" /></div>
          <fieldset><legend>Compte</legend>
            <div class="field"><label for="email">Courriel</label><input id="email" name="email" type="email" required [(ngModel)]="r.email" /></div>
            <div class="field"><label for="pw">Mot de passe <span class="hint">(8 caractères minimum)</span></label>
              <input id="pw" name="pw" type="password" minlength="8" required [(ngModel)]="r.password" autocomplete="new-password" /></div>
          </fieldset>
          <fieldset><legend>Identité et coordonnées</legend>
            <div class="grid two">
              <div class="field"><label for="fn">Prénom</label><input id="fn" name="fn" required [(ngModel)]="r.firstName" /></div>
              <div class="field"><label for="ln">Nom</label><input id="ln" name="ln" required [(ngModel)]="r.lastName" /></div>
              <div class="field"><label for="dob">Date de naissance</label><input id="dob" name="dob" type="date" required [(ngModel)]="r.dateOfBirth" (ngModelChange)="dob.set($event)" /></div>
              <div class="field"><label for="tel">Téléphone</label><input id="tel" name="tel" required [(ngModel)]="r.phone" placeholder="613-555-0101" /></div>
            </div>
            <div class="field"><label for="st">Adresse</label><input id="st" name="st" required [(ngModel)]="r.address.street" /></div>
            <div class="grid three">
              <div class="field"><label for="city">Ville</label><input id="city" name="city" required [(ngModel)]="r.address.city" /></div>
              <div class="field"><label for="prov">Province</label><input id="prov" name="prov" required [(ngModel)]="r.address.province" /></div>
              <div class="field"><label for="pc">Code postal</label><input id="pc" name="pc" required [(ngModel)]="r.address.postalCode" /></div>
            </div>
          </fieldset>
          <fieldset><legend>Personne-ressource en cas d'urgence</legend>
            <div class="grid two">
              <div class="field"><label for="ecn">Nom</label><input id="ecn" name="ecn" required [(ngModel)]="r.emergencyContact.name" /></div>
              <div class="field"><label for="ecp">Téléphone</label><input id="ecp" name="ecp" required [(ngModel)]="r.emergencyContact.phone" /></div>
            </div>
          </fieldset>
          <div class="field"><label for="lvl">Niveau d'habileté</label>
            <select id="lvl" name="lvl" [(ngModel)]="r.skillLevel">
              @for (l of levels; track l.value) { <option [value]="l.value">{{ l.label }}</option> }
            </select>
            <span class="hint">Vous pourrez vous inscrire aux randonnées d'au plus un niveau au-dessus du vôtre. Seul un administrateur peut le modifier ensuite.</span></div>

          <fieldset><legend>Décharge de responsabilité</legend>
            <p class="small">Je reconnais que la randonnée comporte des risques (terrain accidenté, conditions météo, faune) et j'accepte
              de participer aux activités du club à mes propres risques, en respectant les consignes de l'organisateur.</p>
            @if (minor()) {
              <div class="alert warn">Vous avez moins de 18 ans : la décharge doit être acceptée par un tuteur légal.</div>
              <div class="field"><label for="guardian">Nom du tuteur légal</label><input id="guardian" name="guardian" required [(ngModel)]="guardian" /></div>
            }
            <label class="check"><input type="checkbox" name="waiver" [(ngModel)]="r.waiverAccepted" />
              {{ minor() ? 'Le tuteur légal accepte la décharge' : "J'accepte la décharge de responsabilité" }}</label>
          </fieldset>
          <button type="submit" [disabled]="busy() || !f.valid || !r.waiverAccepted">Créer mon compte</button>
        </form>
      }
    </div>
  `,
  styles: [`.narrow { max-width: 760px; }`]
})
export class RegisterPage {
  private api = inject(ApiService);
  protected levels = entries(SKILL_LEVELS);
  protected busy = signal(false);
  protected error = signal('');
  protected done = signal(false);
  protected dob = signal('');
  protected guardian = '';
  protected r: HikerRegistration = {
    invitationCode: '', email: '', password: '', firstName: '', lastName: '', phone: '',
    address: { street: '', city: '', province: '', postalCode: '' }, dateOfBirth: '',
    emergencyContact: { name: '', phone: '' }, skillLevel: 'BEGINNER', waiverAccepted: false, guardianName: null
  };

  protected minor = computed(() => {
    const d = this.dob();
    if (!d) return false;
    const birth = new Date(d + 'T00:00');
    const adult = new Date(birth.getFullYear() + 18, birth.getMonth(), birth.getDate());
    return adult > new Date();
  });

  async submit(): Promise<void> {
    this.busy.set(true);
    this.error.set('');
    try {
      await firstValueFrom(this.api.register({ ...this.r, guardianName: this.minor() ? this.guardian.trim() : null }));
      this.done.set(true);
    } catch (e) {
      this.error.set(errorMessage(e, 'Enregistrement refusé.'));
    } finally {
      this.busy.set(false);
    }
  }
}
