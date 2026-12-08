import { InjectionToken } from '@angular/core';
import { GeoPointDto } from '../../core/models';

export interface MapInstanceHandle {
  setTrailRoute(points: GeoPointDto[], trailLabel?: string): void;
  setMeetingPoint(point: GeoPointDto | null, label?: string): void;
  enablePointSelection(onSelect: (point: GeoPointDto) => void): void;
  invalidateSize(): void;
  destroy(): void;
}

/**
 * Port abstrait de cartographie (Clean Architecture / Bonus Carte de randonnée).
 * Le remplacement d'OpenStreetMap/Leaflet par Google Maps ou Mapbox ne modifie
 * qu'uniquement l'adaptateur implémentant cette interface.
 */
export interface MapProviderAdapter {
  createMap(container: HTMLElement, initialCenter?: GeoPointDto, initialZoom?: number): MapInstanceHandle;
}

export const MAP_PROVIDER_ADAPTER = new InjectionToken<MapProviderAdapter>('MAP_PROVIDER_ADAPTER');
