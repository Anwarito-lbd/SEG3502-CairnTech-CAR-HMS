import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import {
  DIFFICULTY_LABELS,
  GeoPointDto,
  HikeSummaryDto,
  STATUS_LABELS,
  TrailDto
} from '../core/models';
import { HikeMapComponent } from '../infrastructure/map/hike-map.component';

@Component({
  selector: 'app-organizer-page',
  standalone: true,
  imports: [CommonModule, FormsModule, HikeMapComponent],
  template: `
    <div class="page-header">
      <div>
        <h1>Espace Organisateur — Créer & gérer mes randonnées (UC01 / UC08)</h1>
        <p>Choisissez un sentier CCN et cliquez sur la carte pour positionner le point de rencontre exact.</p>
      </div>
    </div>

    @if (feedback) {
      <div class="alert" [class.alert-success]="!isError" [class.alert-error]="isError">{{ feedback }}</div>
    }

    <div class="grid-2">
      <div class="card">
        <h3 style="margin-top:0;">Nouvelle randonnée (UC01)</h3>
        <form (ngSubmit)="create()">
          <div class="field">
            <label>Sentier officiel de la CCN *</label>
            <select name="trail" [(ngModel)]="selectedTrailId" (ngModelChange)="onTrailChange($event)" required>
              @for (t of trails; track t.nccId) {
                <option [value]="t.nccId">{{ t.name }} — {{ diffLabels[t.difficulty] }}</option>
              }
            </select>
          </div>
          <div class="field">
            <label>Titre de la randonnée *</label>
            <input type="text" name="title" [(ngModel)]="title" required placeholder="ex. Sortie matinale au Belvédère" />
          </div>
          <div class="field">
            <label>Description *</label>
            <textarea name="desc" rows="2" [(ngModel)]="description" required placeholder="Équipement conseillé, rythme, objectifs..."></textarea>
          </div>
          <div class="form-grid">
            <div class="field">
              <label>Date et heure de départ *</label>
              <input type="datetime-local" name="start" [(ngModel)]="startDateTime" required />
            </div>
            <div class="field">
              <label>Date limite d'inscription (≤ 14 j avant) *</label>
              <input type="datetime-local" name="deadline" [(ngModel)]="registrationDeadline" required />
            </div>
            <div class="field">
              <label>Durée prévue (minutes) *</label>
              <input type="number" name="dur" [(ngModel)]="plannedDurationMinutes" min="30" required />
            </div>
            <div class="field">
              <label>Capacité maximale *</label>
              <input type="number" name="cap" [(ngModel)]="capacity" min="1" required />
            </div>
          </div>

          <div class="form-grid">
            <div class="field">
              <label>Latitude point de rencontre (carte)</label>
              <input type="number" step="0.00001" name="lat" [(ngModel)]="meetingLat" (ngModelChange)="syncTypedPoint()" />
            </div>
            <div class="field">
              <label>Longitude point de rencontre (carte)</label>
              <input type="number" step="0.00001" name="lon" [(ngModel)]="meetingLon" (ngModelChange)="syncTypedPoint()" />
            </div>
          </div>

          <button type="submit" class="btn btn-primary" style="width:100%;">Publier la randonnée ouverte</button>
        </form>
      </div>

      <div class="card">
        <h3 style="margin-top:0;">Sélection du point de rencontre sur la carte (Bonus)</h3>
        <p style="font-size:0.86rem;color:#475569;">
          Le tracé vert représente le sentier CCN sélectionné. <strong>Cliquez sur la carte</strong> pour déplacer le marqueur ambre du point de rassemblement.
        </p>
        <app-hike-map
          [routePoints]="currentRoute"
          [trailLabel]="currentTrailName"
          [meetingPoint]="pickedPoint"
          [meetingLabel]="title || 'Point de rencontre choisi'"
          [selectable]="true"
          [height]="370"
          (pointSelected)="onMapPointPicked($event)">
        </app-hike-map>
      </div>
    </div>

    <div class="card">
      <h3 style="margin-top:0;">Randonnées sous ma responsabilité (Annulation globale — UC08)</h3>
      <table class="data-table">
        <thead>
          <tr>
            <th>Titre & sentier</th>
            <th>Départ</th>
            <th>Places</th>
            <th>Point de rencontre</th>
            <th>Statut</th>
            <th>Annulation globale (UC08)</th>
          </tr>
        </thead>
        <tbody>
          @for (h of managedHikes; track h.id) {
            <tr>
              <td>
                <strong>{{ h.title }}</strong><br>
                <small style="color:#64748b;">{{ h.trailName }} ({{ diffLabels[h.difficulty] }})</small>
              </td>
              <td>{{ h.startDateTime | date:'yyyy-MM-dd HH:mm' }}</td>
              <td>{{ h.remainingSeats }} / {{ h.capacity }} libres</td>
              <td><small>{{ h.meetingPointLatitude | number:'1.4-4' }}, {{ h.meetingPointLongitude | number:'1.4-4' }}</small></td>
              <td>
                <span class="badge"
                      [class.badge-open]="h.status === 'OPEN'"
                      [class.badge-full]="h.status === 'FULL'"
                      [class.badge-closed]="h.status === 'CLOSED'"
                      [class.badge-cancelled]="h.status === 'CANCELLED'"
                      [class.badge-suspended]="h.status === 'SUSPENDED_NO_LEADER'">
                  {{ statusLabels[h.status] }}
                </span>
              </td>
              <td>
                @if (h.status !== 'CANCELLED' && h.status !== 'COMPLETED') {
                  <div style="display:flex;gap:6px;align-items:center;">
                    <input type="text" [(ngModel)]="cancelReasons[h.id]" placeholder="Motif obligatoire..." style="width:170px;padding:5px 8px;font-size:0.8rem;" />
                    <button class="btn btn-danger btn-sm" (click)="cancelHike(h.id)">Annuler</button>
                  </div>
                } @else if (h.cancellationReason) {
                  <small style="color:#991b1b;">Motif : {{ h.cancellationReason }}</small>
                }
              </td>
            </tr>
          }
        </tbody>
      </table>
    </div>
  `
})
export class OrganizerPageComponent implements OnInit {
  readonly diffLabels = DIFFICULTY_LABELS;
  readonly statusLabels = STATUS_LABELS;

  trails: TrailDto[] = [];
  managedHikes: HikeSummaryDto[] = [];
  cancelReasons: Record<string, string> = {};

  selectedTrailId = '';
  title = '';
  description = '';
  startDateTime = '';
  registrationDeadline = '';
  plannedDurationMinutes = 150;
  capacity = 10;
  meetingLat = 45.5186;
  meetingLon = -75.9502;

  currentRoute: GeoPointDto[] = [];
  currentTrailName = '';
  pickedPoint: GeoPointDto | null = null;

  feedback = '';
  isError = false;

  constructor(private readonly api: ApiService) {}

  ngOnInit(): void {
    const start = new Date();
    start.setDate(start.getDate() + 9);
    start.setHours(9, 30, 0, 0);
    const dead = new Date();
    dead.setDate(dead.getDate() + 5);
    dead.setHours(18, 0, 0, 0);
    this.startDateTime = this.toLocalIso(start);
    this.registrationDeadline = this.toLocalIso(dead);

    this.api.listTrails().subscribe((list) => {
      this.trails = list;
      if (list.length > 0) {
        this.selectedTrailId = list[0].nccId;
        this.onTrailChange(list[0].nccId);
      }
    });
    this.loadManaged();
  }

  loadManaged(): void {
    this.api.listManageableHikes().subscribe((list) => (this.managedHikes = list));
  }

  onTrailChange(nccId: string): void {
    const t = this.trails.find((x) => x.nccId === nccId);
    if (!t) return;
    this.currentTrailName = t.name;
    this.currentRoute = t.routePoints;
    this.meetingLat = t.latitude;
    this.meetingLon = t.longitude;
    this.pickedPoint = { latitude: t.latitude, longitude: t.longitude };
  }

  onMapPointPicked(pt: GeoPointDto): void {
    this.meetingLat = pt.latitude;
    this.meetingLon = pt.longitude;
    this.pickedPoint = pt;
  }

  syncTypedPoint(): void {
    if (Number.isFinite(this.meetingLat) && Number.isFinite(this.meetingLon)) {
      this.pickedPoint = { latitude: Number(this.meetingLat), longitude: Number(this.meetingLon) };
    }
  }

  create(): void {
    this.api
      .createHike({
        trailId: this.selectedTrailId,
        title: this.title,
        description: this.description || `Sortie guidée sur ${this.currentTrailName}`,
        startDateTime: this.normalizeDateTime(this.startDateTime),
        plannedDurationMinutes: Number(this.plannedDurationMinutes),
        registrationDeadline: this.normalizeDateTime(this.registrationDeadline),
        capacity: Number(this.capacity),
        meetingPointLatitude: Number(this.meetingLat),
        meetingPointLongitude: Number(this.meetingLon)
      })
      .subscribe({
        next: () => {
          this.feedback = `Randonnée "${this.title}" créée à l'état OPEN avec point de rencontre (${this.meetingLat.toFixed(4)}, ${this.meetingLon.toFixed(4)}).`;
          this.isError = false;
          this.title = '';
          this.description = '';
          this.loadManaged();
        },
        error: (err) => {
          this.feedback = err.error?.error ?? 'Refus de création de la randonnée.';
          this.isError = true;
        }
      });
  }

  cancelHike(hikeId: string): void {
    const reason = (this.cancelReasons[hikeId] || '').trim();
    if (!reason) {
      this.feedback = "Veuillez saisir un motif obligatoire avant d'annuler la randonnée.";
      this.isError = true;
      return;
    }
    this.api.cancelHike(hikeId, reason).subscribe({
      next: () => {
        this.feedback = 'Randonnée annulée et participants avisés par courriel.';
        this.isError = false;
        this.loadManaged();
      },
      error: (err) => {
        this.feedback = err.error?.error ?? "Refus d'annulation.";
        this.isError = true;
      }
    });
  }

  private toLocalIso(d: Date): string {
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
  }

  private normalizeDateTime(v: string): string {
    return v.length === 16 ? `${v}:00` : v;
  }
}
