import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiService } from '../core/api.service';
import { TrailView, SEASON_LABELS, SKILL_LABELS, errorMessage, label } from '../core/models';
import { TrailMapComponent } from '../map/trail-map.component';
import { LatLon } from '../map/trail-map.port';

@Component({
  selector: 'app-create-hike',
  standalone: true,
  imports: [FormsModule, TrailMapComponent],
  template: `
    <section class="page-head">
      <p class="eyebrow">Organisateur</p>
      <h1>Créer une randonnée</h1>
      <p>Cliquez sur la carte pour placer le point de rencontre. Le tracé vient du catalogue CCN.</p>
    </section>
    @if (error) { <p class="alert">{{ error }}</p> }
    <div class="layout">
      <form class="card stack-form" (ngSubmit)="submit()">
        <label>Sentier
          <select name="trail" [(ngModel)]="trailId" (ngModelChange)="onTrail()" required>
            @for (trail of trails; track trail.id) {
              <option [value]="trail.id">{{ trail.name }} — {{ label(skillLabels, trail.difficulty) }}, {{ label(seasonLabels, trail.season) }}</option>
            }
          </select>
        </label>
        <label>Titre <input name="title" [(ngModel)]="title" required></label>
        <label>Description <textarea name="description" [(ngModel)]="description" rows="3" required></textarea></label>
        <div class="split">
          <label>Début <input name="start" type="datetime-local" [(ngModel)]="start" required></label>
          <label>Durée (min) <input name="duration" type="number" min="1" [(ngModel)]="duration" required></label>
        </div>
        <div class="split">
          <label>Date limite <input name="deadline" type="datetime-local" [(ngModel)]="deadline" required></label>
          <label>Capacité <input name="capacity" type="number" min="1" [(ngModel)]="capacity" required></label>
        </div>
        <p class="meta">Point de rencontre : {{ meeting ? meeting.latitude + ', ' + meeting.longitude : 'cliquez sur la carte' }}</p>
        <button class="btn btn-primary" type="submit" [disabled]="!meeting">Enregistrer la randonnée</button>
      </form>
      <aside class="card map-card">
        <h2>{{ current?.name || 'Sentier' }}</h2>
        <app-trail-map [route]="route" [meetingPoint]="meeting" [interactive]="true" (meetingChange)="meeting = $event"></app-trail-map>
      </aside>
    </div>
  `
})
export class CreateHikeComponent implements OnInit {
  trails: TrailView[] = [];
  trailId = '';
  title = '';
  description = '';
  start = '';
  deadline = '';
  duration = 120;
  capacity = 12;
  meeting: LatLon | null = null;
  route: LatLon[] = [];
  error = '';
  readonly skillLabels = SKILL_LABELS;
  readonly seasonLabels = SEASON_LABELS;
  readonly label = label;

  constructor(private readonly api: ApiService, private readonly router: Router) {}

  ngOnInit(): void {
    this.api.trails().subscribe({
      next: (trails) => {
        this.trails = trails;
        if (trails.length > 0) {
          this.trailId = trails[0].id;
          this.onTrail();
        }
      },
      error: (err) => this.error = errorMessage(err)
    });
  }

  get current(): TrailView | undefined {
    return this.trails.find((trail) => trail.id === this.trailId);
  }

  onTrail(): void {
    const trail = this.current;
    if (!trail) return;
    this.route = trail.route;
    this.meeting = { latitude: trail.startLatitude, longitude: trail.startLongitude };
  }

  submit(): void {
    if (!this.meeting) return;
    this.api.createHike({
      trailId: this.trailId,
      title: this.title,
      description: this.description,
      startDateTime: toLocalDateTime(this.start),
      plannedDurationMinutes: Number(this.duration),
      registrationDeadline: toLocalDateTime(this.deadline),
      capacity: Number(this.capacity),
      meetingPointLatitude: this.meeting.latitude,
      meetingPointLongitude: this.meeting.longitude
    }).subscribe({
      next: (hike) => this.router.navigate(['/randonnees', hike.id]),
      error: (err) => this.error = errorMessage(err)
    });
  }
}

function toLocalDateTime(value: string): string {
  return value.length === 16 ? `${value}:00` : value;
}
