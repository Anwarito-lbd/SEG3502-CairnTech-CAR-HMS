import { Injectable } from '@angular/core';
import * as L from 'leaflet';
import { GeoPointDto } from '../../core/models';
import { MapInstanceHandle, MapProviderAdapter } from './map-provider';

/**
 * Adaptateur concret Leaflet + OpenStreetMap (isolé dans infrastructure/map).
 */
@Injectable()
export class LeafletMapAdapter implements MapProviderAdapter {
  createMap(
    container: HTMLElement,
    initialCenter: GeoPointDto = { latitude: 45.4892, longitude: -75.8621 },
    initialZoom = 12
  ): MapInstanceHandle {
    const map = L.map(container, {
      center: [initialCenter.latitude, initialCenter.longitude],
      zoom: initialZoom
    });

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 18,
      attribution: '&copy; OpenStreetMap contributors | Données CCN'
    }).addTo(map);

    let routeLayer: L.Polyline | null = null;
    let startMarker: L.CircleMarker | null = null;
    let meetingMarker: L.Marker | null = null;
    let clickHandler: ((e: L.LeafletMouseEvent) => void) | null = null;

    const meetingIcon = L.divIcon({
      className: 'cairn-meeting-pin',
      html: `<div style="width:22px;height:22px;border-radius:50%;background:#d97706;border:3px solid #fff;box-shadow:0 2px 6px rgba(0,0,0,0.4);"></div>`,
      iconSize: [22, 22],
      iconAnchor: [11, 11]
    });

    const fitVisibleLayers = (): void => {
      const bounds = L.latLngBounds([]);
      if (routeLayer) {
        bounds.extend(routeLayer.getBounds());
      }
      if (meetingMarker) {
        bounds.extend(meetingMarker.getLatLng());
      }
      if (bounds.isValid()) {
        map.fitBounds(bounds, { padding: [28, 28], maxZoom: 14 });
      }
    };

    return {
      setTrailRoute(points: GeoPointDto[], trailLabel?: string): void {
        if (routeLayer) {
          map.removeLayer(routeLayer);
          routeLayer = null;
        }
        if (startMarker) {
          map.removeLayer(startMarker);
          startMarker = null;
        }
        if (!points || points.length === 0) return;

        const latLngs: L.LatLngExpression[] = points.map((p) => [p.latitude, p.longitude]);
        routeLayer = L.polyline(latLngs, {
          color: '#1b4332',
          weight: 5,
          opacity: 0.88
        }).addTo(map);

        if (trailLabel) {
          routeLayer.bindPopup(`<strong>Tracé du sentier :</strong> ${trailLabel}`);
        }

        startMarker = L.circleMarker([points[0].latitude, points[0].longitude], {
          radius: 7,
          color: '#ffffff',
          weight: 2,
          fillColor: '#2d6a4f',
          fillOpacity: 1
        })
          .addTo(map)
          .bindPopup(`<strong>Départ officiel CCN</strong>${trailLabel ? '<br>' + trailLabel : ''}`);

        fitVisibleLayers();
      },

      setMeetingPoint(point: GeoPointDto | null, label?: string): void {
        if (meetingMarker) {
          map.removeLayer(meetingMarker);
          meetingMarker = null;
        }
        if (!point) return;

        meetingMarker = L.marker([point.latitude, point.longitude], { icon: meetingIcon })
          .addTo(map)
          .bindPopup(
            `<strong>Point de rencontre</strong>${label ? '<br>' + label : ''}<br>` +
              `<small>${point.latitude.toFixed(4)}, ${point.longitude.toFixed(4)}</small>`
          );

        fitVisibleLayers();
      },

      enablePointSelection(onSelect: (point: GeoPointDto) => void): void {
        if (clickHandler) {
          map.off('click', clickHandler);
        }
        clickHandler = (e: L.LeafletMouseEvent) => {
          onSelect({ latitude: Number(e.latlng.lat.toFixed(5)), longitude: Number(e.latlng.lng.toFixed(5)) });
        };
        map.on('click', clickHandler);
      },

      invalidateSize(): void {
        setTimeout(() => map.invalidateSize(), 60);
      },

      destroy(): void {
        map.remove();
      }
    };
  }
}
