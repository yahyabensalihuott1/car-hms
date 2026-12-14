import { Injectable } from '@angular/core';
import * as L from 'leaflet';
import { GeoPoint } from '../core/models';
import { MapAdapter, MapView, MarkerKind } from './map-adapter';

/** Adaptateur de cartographie : Leaflet avec les tuiles d'OpenStreetMap (gratuit, sans clé). */
@Injectable()
export class LeafletMapAdapter extends MapAdapter {
  create(element: HTMLElement): MapView {
    return new LeafletMapView(element);
  }
}

const PARK_CENTER: L.LatLngExpression = [45.55, -75.85]; // parc de la Gatineau

const MARKER_STYLE: Record<MarkerKind, { color: string; letter: string }> = {
  start: { color: '#2f6b4f', letter: 'D' },
  meeting: { color: '#c2410c', letter: 'R' }
};

class LeafletMapView implements MapView {
  private map: L.Map;
  private route = L.featureGroup();
  private markers = new Map<MarkerKind, L.Marker>();

  constructor(element: HTMLElement) {
    this.map = L.map(element, { scrollWheelZoom: false }).setView(PARK_CENTER, 11);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 18,
      attribution: '&copy; contributeurs d\'<a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> · Sentiers : CCN'
    }).addTo(this.map);
    this.route.addTo(this.map);
    // La taille du conteneur peut changer après l'affichage (onglets, grilles).
    setTimeout(() => this.map.invalidateSize(), 0);
  }

  showRoute(segments: GeoPoint[][]): void {
    this.route.clearLayers();
    segments.forEach((s) =>
      L.polyline(s.map((p) => [p.latitude, p.longitude] as L.LatLngTuple), { color: '#1d4ed8', weight: 4, opacity: 0.85 })
        .addTo(this.route)
    );
  }

  setMarker(kind: MarkerKind, point: GeoPoint | null, label: string): void {
    this.markers.get(kind)?.remove();
    this.markers.delete(kind);
    if (!point) return;
    const style = MARKER_STYLE[kind];
    const icon = L.divIcon({
      className: 'map-pin',
      html: `<span style="background:${style.color}">${style.letter}</span>`,
      iconSize: [28, 28],
      iconAnchor: [14, 14]
    });
    const marker = L.marker([point.latitude, point.longitude], { icon, title: label }).bindTooltip(label).addTo(this.map);
    this.markers.set(kind, marker);
  }

  fit(): void {
    const bounds = L.latLngBounds([]);
    this.route.eachLayer((l) => bounds.extend((l as L.Polyline).getBounds()));
    this.markers.forEach((m) => bounds.extend(m.getLatLng()));
    if (bounds.isValid()) this.map.fitBounds(bounds, { padding: [24, 24], maxZoom: 15, animate: false });
  }

  onClick(handler: (point: GeoPoint) => void): void {
    this.map.on('click', (e: L.LeafletMouseEvent) => handler({ latitude: e.latlng.lat, longitude: e.latlng.lng }));
  }

  destroy(): void {
    this.map.remove();
  }
}
