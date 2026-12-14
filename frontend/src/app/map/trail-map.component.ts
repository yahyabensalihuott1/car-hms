import { AfterViewInit, Component, ElementRef, OnDestroy, effect, inject, input, output, viewChild } from '@angular/core';
import { GeoPoint } from '../core/models';
import { MapAdapter, MapView } from './map-adapter';

/**
 * Carte d'un sentier : tracé, point de départ (D) et point de rencontre (R).
 * Avec [pickable], un clic choisit le point de rencontre (Créer une randonnée).
 */
@Component({
  selector: 'app-trail-map',
  template: `
    <div class="map" #host [style.height]="height()"></div>
    <p class="legend">
      <span class="dot start"></span> Départ du sentier
      <span class="dot meeting"></span> Point de rencontre
      @if (pickable()) { <em>— cliquez sur la carte pour choisir le point de rencontre</em> }
    </p>
  `,
  styles: [`
    .map { width: 100%; border-radius: 10px; border: 1px solid var(--line); }
    .legend { font-size: .85rem; color: var(--muted); margin: .4rem 0 0; display: flex; gap: .5rem; align-items: center; flex-wrap: wrap; }
    .dot { width: 12px; height: 12px; border-radius: 50%; display: inline-block; margin-left: .4rem; }
    .dot.start { background: #2f6b4f; } .dot.meeting { background: #c2410c; }
  `]
})
export class TrailMapComponent implements AfterViewInit, OnDestroy {
  private adapter = inject(MapAdapter);
  private host = viewChild.required<ElementRef<HTMLElement>>('host');
  private view?: MapView;

  readonly route = input<GeoPoint[][]>([]);
  readonly start = input<GeoPoint | null>(null);
  readonly meetingPoint = input<GeoPoint | null>(null);
  readonly pickable = input(false);
  readonly height = input('360px');
  readonly picked = output<GeoPoint>();

  constructor() {
    // Redessine quand le tracé change (nouveau sentier) : recadre la vue.
    effect(() => {
      const route = this.route();
      const start = this.start();
      if (!this.view) return;
      this.view.showRoute(route);
      this.view.setMarker('start', start, 'Départ du sentier');
      this.view.fit();
    });
    effect(() => {
      const meeting = this.meetingPoint();
      this.view?.setMarker('meeting', meeting, 'Point de rencontre');
    });
  }

  ngAfterViewInit(): void {
    this.view = this.adapter.create(this.host().nativeElement);
    this.view.showRoute(this.route());
    this.view.setMarker('start', this.start(), 'Départ du sentier');
    this.view.setMarker('meeting', this.meetingPoint(), 'Point de rencontre');
    this.view.fit();
    if (this.pickable()) this.view.onClick((p) => this.picked.emit(p));
  }

  ngOnDestroy(): void {
    this.view?.destroy();
  }
}
