import { GeoPoint } from '../core/models';

/**
 * Port de cartographie (bonus « Carte de randonnée »).
 * Les composants n'utilisent que cette interface ; le fournisseur de cartes réel
 * (Leaflet + OpenStreetMap) est confiné dans un adaptateur (LeafletMapAdapter).
 * Changer de fournisseur = écrire un autre adaptateur et changer une ligne dans app.config.ts.
 */
export abstract class MapAdapter {
  abstract create(element: HTMLElement): MapView;
}

export type MarkerKind = 'start' | 'meeting';

export interface MapView {
  /** Affiche le tracé d'un sentier (remplace le précédent). */
  showRoute(segments: GeoPoint[][]): void;
  /** Place (ou déplace) un marqueur ; null le retire. */
  setMarker(kind: MarkerKind, point: GeoPoint | null, label: string): void;
  /** Cadre la vue sur le tracé et les marqueurs. */
  fit(): void;
  /** Appelé quand l'utilisateur clique sur la carte. */
  onClick(handler: (point: GeoPoint) => void): void;
  destroy(): void;
}
