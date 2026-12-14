import { Injectable, computed, inject, signal } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { ApiService } from './api.service';
import { Role, Session } from './models';

/** Session de l'utilisateur (Se connecter / Se déconnecter). La vérification réelle est faite par le backend. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private api = inject(ApiService);
  private router = inject(Router);

  readonly session = signal<Session | null>(null);
  readonly loaded = signal(false);
  readonly loggedIn = computed(() => this.session() !== null);
  readonly isHiker = computed(() => this.has('HIKER'));
  readonly isOrganizer = computed(() => this.has('ORGANIZER'));
  readonly isAdmin = computed(() => this.has('ADMINISTRATOR'));

  has(role: Role): boolean {
    return this.session()?.roles.includes(role) ?? false;
  }

  async load(): Promise<void> {
    try {
      this.session.set(await firstValueFrom(this.api.session()));
    } catch {
      this.session.set(null);
    } finally {
      this.loaded.set(true);
    }
  }

  async login(email: string, password: string): Promise<void> {
    this.session.set(await firstValueFrom(this.api.login(email, password)));
  }

  /** Se déconnecter : la session est terminée et la page publique des randonnées est affichée. */
  async logout(): Promise<void> {
    try {
      await firstValueFrom(this.api.logout());
    } finally {
      this.session.set(null);
      await this.router.navigateByUrl('/randonnees');
    }
  }
}

/** Garde de route : exige une session et, au besoin, un des rôles donnés. */
export function roleGuard(...roles: Role[]): CanActivateFn {
  return async () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.loaded()) await auth.load();
    if (!auth.loggedIn()) return router.createUrlTree(['/connexion']);
    if (roles.length && !roles.some((r) => auth.has(r))) return router.createUrlTree(['/randonnees']);
    return true;
  };
}
