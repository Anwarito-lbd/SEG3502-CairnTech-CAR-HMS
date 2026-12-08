import {
  AfterViewInit,
  Component,
  ElementRef,
  EventEmitter,
  Inject,
  Input,
  OnChanges,
  OnDestroy,
  Output,
  SimpleChanges,
  ViewChild
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { GeoPointDto } from '../../core/models';
import { MAP_PROVIDER_ADAPTER, MapInstanceHandle, MapProviderAdapter } from './map-provider';

@Component({
  selector: 'app-hike-map',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="map-shell">
      <div #mapHost class="map-canvas" [style.height.px]="height"></div>
      <div class="map-legend">
        <span><i class="dot dot-trail"></i> Tracé du sentier CCN</span>
        <span><i class="dot dot-meet"></i> Point de rencontre</span>
        @if (selectable) {
          <span class="hint">Cliquez sur la carte pour choisir le point de rencontre</span>
        }
      </div>
    </div>
  `,
  styles: [`
    .map-shell {
      border: 1px solid #cbd5e1;
      border-radius: 9px;
      overflow: hidden;
      background: #e2e8f0;
    }
    .map-canvas {
      width: 100%;
    }
    .map-legend {
      display: flex;
      gap: 16px;
      align-items: center;
      flex-wrap: wrap;
      padding: 7px 12px;
      background: #f8fafc;
      border-top: 1px solid #e2e8f0;
      font-size: 0.8rem;
      color: #334155;
      font-weight: 600;
    }
    .dot {
      display: inline-block;
      width: 11px;
      height: 11px;
      border-radius: 50%;
      margin-right: 5px;
      vertical-align: middle;
    }
    .dot-trail { background: #1b4332; }
    .dot-meet { background: #d97706; }
    .hint { color: #b45309; margin-left: auto; }
  `]
})
export class HikeMapComponent implements AfterViewInit, OnChanges, OnDestroy {
  @ViewChild('mapHost', { static: true }) mapHost!: ElementRef<HTMLElement>;

  @Input() routePoints: GeoPointDto[] = [];
  @Input() trailLabel = '';
  @Input() meetingPoint: GeoPointDto | null = null;
  @Input() meetingLabel = '';
  @Input() selectable = false;
  @Input() height = 320;

  @Output() pointSelected = new EventEmitter<GeoPointDto>();

  private handle: MapInstanceHandle | null = null;

  constructor(@Inject(MAP_PROVIDER_ADAPTER) private readonly mapProvider: MapProviderAdapter) {}

  ngAfterViewInit(): void {
    const initial = this.meetingPoint ?? this.routePoints[0] ?? { latitude: 45.4892, longitude: -75.8621 };
    this.handle = this.mapProvider.createMap(this.mapHost.nativeElement, initial, 12);
    this.syncLayers();
    if (this.selectable) {
      this.handle.enablePointSelection((pt) => {
        this.meetingPoint = pt;
        this.handle?.setMeetingPoint(pt, this.meetingLabel || 'Point choisi');
        this.pointSelected.emit(pt);
      });
    }
    this.handle.invalidateSize();
  }

  ngOnChanges(_changes: SimpleChanges): void {
    if (this.handle) {
      this.syncLayers();
      this.handle.invalidateSize();
    }
  }

  ngOnDestroy(): void {
    this.handle?.destroy();
    this.handle = null;
  }

  private syncLayers(): void {
    if (!this.handle) return;
    this.handle.setTrailRoute(this.routePoints ?? [], this.trailLabel);
    this.handle.setMeetingPoint(this.meetingPoint, this.meetingLabel);
  }
}
