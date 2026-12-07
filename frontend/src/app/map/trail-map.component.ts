import { Component, EventEmitter, Inject, Input, OnChanges, OnDestroy, Output, SimpleChanges, ViewChild, ElementRef, AfterViewInit } from '@angular/core';
import { LeafletOsmAdapter } from './leaflet-osm.adapter';
import { LatLon, TrailMapHandle, TrailMapPort } from './trail-map.port';

export const TRAIL_MAP = 'TRAIL_MAP';

@Component({
  selector: 'app-trail-map',
  standalone: true,
  template: `<div #host class="map-host" role="application" aria-label="Carte du sentier"></div>`
})
export class TrailMapComponent implements AfterViewInit, OnChanges, OnDestroy {
  @Input() route: LatLon[] = [];
  @Input() meetingPoint: LatLon | null = null;
  @Input() interactive = false;
  @Output() meetingChange = new EventEmitter<LatLon>();
  @ViewChild('host') host?: ElementRef<HTMLElement>;

  private handle: TrailMapHandle | null = null;

  constructor(@Inject(TRAIL_MAP) private readonly maps: TrailMapPort) {}

  ngAfterViewInit(): void {
    this.render();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (!this.handle) return;
    if (changes['route'] || changes['interactive']) {
      this.render();
    } else if (changes['meetingPoint']) {
      this.handle.setMeetingPoint(this.meetingPoint);
    }
  }

  ngOnDestroy(): void {
    this.handle?.destroy();
  }

  private render(): void {
    if (!this.host) return;
    this.handle?.destroy();
    this.handle = this.maps.mount(
      this.host.nativeElement,
      { route: this.route, meetingPoint: this.meetingPoint, interactive: this.interactive },
      this.interactive ? (point) => this.meetingChange.emit(point) : null
    );
  }
}

export const trailMapProvider = { provide: TRAIL_MAP, useClass: LeafletOsmAdapter };
