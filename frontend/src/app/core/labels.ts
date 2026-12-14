/** Libellés français des valeurs du domaine. */

export const DIFFICULTIES: Record<string, string> = {
  EASY: 'Facile',
  MODERATE: 'Modéré',
  DIFFICULT: 'Difficile',
  VERY_DIFFICULT: 'Très difficile'
};

export const SKILL_LEVELS: Record<string, string> = {
  BEGINNER: 'Débutant',
  INTERMEDIATE: 'Intermédiaire',
  ADVANCED: 'Avancé',
  EXPERT: 'Expert'
};

export const HIKE_STATUSES: Record<string, string> = {
  OPEN: 'Ouverte',
  FULL: 'Complète',
  CLOSED: 'Fermée',
  CANCELLED: 'Annulée'
};

export const REGISTRATION_STATUSES: Record<string, string> = {
  CONFIRMED: 'Confirmée',
  WAITLISTED: "En liste d'attente",
  CANCELLED: 'Annulée'
};

export const MEMBERSHIP_STATUSES: Record<string, string> = {
  ACTIVE: 'Active',
  EXPIRED: 'Expirée',
  SUSPENDED: 'Suspendue'
};

export const SEASONS: Record<string, string> = {
  SUMMER: 'Été (mai à octobre)',
  WINTER: 'Hiver (novembre à avril)',
  ALL_YEAR: "Toute l'année"
};

export function label(map: Record<string, string>, key: string | null | undefined): string {
  return key ? map[key] ?? key : '';
}

export function entries(map: Record<string, string>): { value: string; label: string }[] {
  return Object.entries(map).map(([value, l]) => ({ value, label: l }));
}

/** « 2026-12-14T09:00:00 » → « lun. 14 déc. 2026, 09 h 00 ». */
export function formatDateTime(iso: string | null | undefined): string {
  if (!iso) return '';
  const d = new Date(iso);
  return d.toLocaleDateString('fr-CA', { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' }) +
    ', ' + d.toLocaleTimeString('fr-CA', { hour: '2-digit', minute: '2-digit' });
}

/** Date locale au format AAAA-MM-JJ (champ <input type="date">), décalée de n jours. */
export function localIsoDate(offsetDays = 0): string {
  const d = new Date();
  d.setDate(d.getDate() + offsetDays);
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

export function formatDate(iso: string | null | undefined): string {
  if (!iso) return '';
  return new Date(iso + (iso.length === 10 ? 'T00:00' : '')).toLocaleDateString('fr-CA', { day: 'numeric', month: 'long', year: 'numeric' });
}
