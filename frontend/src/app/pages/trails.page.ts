import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ApiService } from '../core/api.service';
import { DIFFICULTY_LABELS, GeoPointDto, TrailDto } from '../core/models';
import { HikeMapComponent } from '../infrastructure/map/hike-map.component';

@Component({
  selector: 'app-trails-page',
  standalone: true,
  imports: [CommonModule, HikeMapComponent],
  template: `
    <div class="page-header">
      <div>
        <h1>Sentiers officiels de la CCN</h1>
        <p>Catalogue local synchronisé avec les données ouvertes de la Commission de la capitale nationale.</p>
      </div>
    </div>

    <div class="grid-2">
      <div>
        @for (t of trails; track t.id) {
          <div class="card" style="cursor:pointer;"
               [style.borderColor]="selected?.id === t.id ? '#1b4332' : '#e2e8f0'"
               [style.borderWidth.px]="selected?.id === t.id ? 2 : 1"
               (click)="selectTrail(t)">
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <h3 style="margin:0;">{{ t.name }}</h3>
              <span class="badge badge-diff">{{ diffLabels[t.difficulty] }}</span>
            </div>
            <div style="font-size:0.85rem;color:#475569;margin-top:8px;">
              <div><strong>Code CCN :</strong> {{ t.nccId }} — <strong>Secteur :</strong> {{ t.sector }}</div>
              <div><strong>Type :</strong> {{ t.trailType }} — <strong>Surface :</strong> {{ t.surface }}</div>
              @if (t.parkingDescription) {
                <div><strong>Stationnement :</strong> {{ t.parkingDescription }}</div>
              }
            </div>
          </div>
        }
      </div>

      <div>
        @if (selected; as s) {
          <div class="card" style="position:sticky;top:76px;">
            <h3 style="margin-top:0;">Itinéraire sur carte — {{ s.name }}</h3>
            <p style="font-size:0.86rem;color:#475569;">
              Départ : {{ s.latitude | number:'1.4-4' }}, {{ s.longitude | number:'1.4-4' }} ({{ s.routePoints.length }} points GPS)
            </p>
            <app-hike-map
              [routePoints]="s.routePoints"
              [trailLabel]="s.name"
              [meetingPoint]="trailheadPoint"
              [meetingLabel]="'Point de départ CCN — ' + s.name"
              [height]="380">
            </app-hike-map>
          </div>
        }
      </div>
    </div>
  `
})
export class TrailsPageComponent implements OnInit {
  readonly diffLabels = DIFFICULTY_LABELS;
  trails: TrailDto[] = [];
  selected: TrailDto | null = null;
  trailheadPoint: GeoPointDto | null = null;

  constructor(private readonly api: ApiService) {}

  ngOnInit(): void {
    this.api.listTrails().subscribe((list) => {
      this.trails = list;
      if (list.length > 0) this.selectTrail(list[0]);
    });
  }

  selectTrail(t: TrailDto): void {
    this.selected = t;
    this.trailheadPoint = { latitude: t.latitude, longitude: t.longitude };
  }
}
