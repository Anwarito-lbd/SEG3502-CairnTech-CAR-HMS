import {
  LatLngBounds,
  LeafletMouseEvent,
  Map as LeafletMap,
  Marker,
  divIcon,
  latLngBounds,
  map as createMap,
  marker,
  polyline,
  tileLayer
} from 'leaflet';
import { LatLon, TrailMapHandle, TrailMapPort, TrailMapView } from './trail-map.port';

const meetingIcon = divIcon({
  className: 'meeting-pin',
  html: '<span></span>',
  iconSize: [22, 22],
  iconAnchor: [11, 11]
});

/** Adaptateur Leaflet + tuiles OpenStreetMap. Remplacer ce fichier change de fournisseur de carte. */
export class LeafletOsmAdapter implements TrailMapPort {
  mount(host: HTMLElement, view: TrailMapView, onPick: ((point: LatLon) => void) | null): TrailMapHandle {
    const center = view.meetingPoint ?? view.route[0] ?? { latitude: 45.5, longitude: -75.85 };
    const map = createMap(host, {
      scrollWheelZoom: true,
      attributionControl: true
    }).setView([center.latitude, center.longitude], 13);
    tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 18,
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
    }).addTo(map);

    const line = view.route.length > 1
      ? polyline(view.route.map((point) => [point.latitude, point.longitude]), {
          color: '#1f4d3a',
          weight: 5,
          opacity: 0.9
        }).addTo(map)
      : null;

    let pin: Marker | null = null;
    const place = (point: LatLon | null) => {
      if (pin) {
        map.removeLayer(pin);
        pin = null;
      }
      if (!point) return;
      pin = marker([point.latitude, point.longitude], { icon: meetingIcon }).addTo(map);
      pin.bindTooltip('Point de rencontre', { direction: 'top', offset: [0, -8] });
    };
    place(view.meetingPoint);

    const bounds = collectBounds(view);
    if (bounds?.isValid()) map.fitBounds(bounds, { padding: [28, 28], maxZoom: 15 });
    if (view.interactive && onPick) {
      map.getContainer().style.cursor = 'crosshair';
      map.on('click', (event: LeafletMouseEvent) => {
        const picked = { latitude: round(event.latlng.lat), longitude: round(event.latlng.lng) };
        place(picked);
        onPick(picked);
      });
    }
    window.setTimeout(() => map.invalidateSize(), 0);

    return {
      setMeetingPoint: place,
      destroy: () => {
        line?.remove();
        map.remove();
      }
    };
  }
}

function collectBounds(view: TrailMapView): LatLngBounds | null {
  const points = [...view.route];
  if (view.meetingPoint) points.push(view.meetingPoint);
  if (points.length === 0) return null;
  return latLngBounds(points.map((point) => [point.latitude, point.longitude]));
}

function round(value: number): number {
  return Math.round(value * 100000) / 100000;
}
