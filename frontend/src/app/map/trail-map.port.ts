export interface LatLon {
  latitude: number;
  longitude: number;
}

export interface TrailMapView {
  route: LatLon[];
  meetingPoint: LatLon | null;
  interactive: boolean;
}

export interface TrailMapHandle {
  setMeetingPoint(point: LatLon | null): void;
  destroy(): void;
}

/** Port du fournisseur de carte. Seul l'adaptateur connaît Leaflet et OpenStreetMap. */
export interface TrailMapPort {
  mount(
    host: HTMLElement,
    view: TrailMapView,
    onPick: ((point: LatLon) => void) | null
  ): TrailMapHandle;
}
