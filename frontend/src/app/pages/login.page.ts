import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';

/** Se connecter. */
@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="page narrow">
      <div class="card">
        <h1>Se connecter</h1>
        <p class="lead">Accédez aux fonctions de votre rôle : randonneur, organisateur ou administrateur.</p>
        @if (error()) { <div class="alert error">{{ error() }}</div> }
        <form (ngSubmit)="submit()">
          <div class="field"><label for="email">Courriel</label>
            <input id="email" name="email" type="email" autocomplete="username" required [(ngModel)]="email" /></div>
          <div class="field"><label for="password">Mot de passe</label>
            <input id="password" name="password" type="password" autocomplete="current-password" required [(ngModel)]="password" /></div>
          <button type="submit" [disabled]="busy() || !email || !password">Se connecter</button>
        </form>
        <p class="small muted">Nouveau membre avec un code d'invitation ? <a routerLink="/inscription-membre">S'enregistrer</a></p>
      </div>
    </div>
  `,
  styles: [`.narrow { max-width: 440px; }`]
})
export class LoginPage {
  private auth = inject(AuthService);
  private router = inject(Router);
  protected email = '';
  protected password = '';
  protected busy = signal(false);
  protected error = signal('');

  async submit(): Promise<void> {
    this.busy.set(true);
    this.error.set('');
    try {
      await this.auth.login(this.email.trim(), this.password);
      const target = this.auth.isAdmin() ? '/admin/randonneurs' : this.auth.isOrganizer() ? '/organisateur/randonnees' : '/randonnees';
      await this.router.navigateByUrl(target);
    } catch (e) {
      this.error.set(errorMessage(e, 'Courriel ou mot de passe invalide'));
      this.password = '';
    } finally {
      this.busy.set(false);
    }
  }
}
