import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { HikeDetail, HikeSummary, SKILL_LABELS, STATUS_LABELS, errorMessage, formatWhen, label } from '../core/models';
import { TrailMapComponent } from '../map/trail-map.component';
import { LatLon } from '../map/trail-map.port';

@Component({
  selector: 'app-catalog',
  standalone: true,
  imports: [FormsModule, RouterLink, TrailMapComponent],
  template: `
    <section class="page-head">
      <p class="eyebrow">Parc de la Gatineau</p>
      <h1>Randonnées ouvertes</h1>
      <p>Le catalogue est public. Choisissez une sortie pour voir le tracé du sentier et le point de rencontre.</p>
    </section>
    <form class="filters" (ngSubmit)="load()">
      <label>Sentier <input name="trail" [(ngModel)]="trailName" placeholder="Nom du sentier"></label>
      <label>Date <input name="date" type="date" [(ngModel)]="date"></label>
      <label>Difficulté
        <select name="difficulty" [(ngModel)]="difficulty">
          <option value="">Toutes</option>
          @for (skill of skills; track skill) {
            <option [value]="skill">{{ label(skillLabels, skill) }}</option>
          }
        </select>
      </label>
      <button class="btn btn-primary" type="submit">Filtrer</button>
    </form>
    @if (error) { <p class="alert">{{ error }}</p> }
    <div class="layout">
      <div class="stack">
        @if (hikes.length === 0 && !error) {
          <p class="empty">Aucune randonnée ouverte ne correspond à ces critères.</p>
        }
        @for (hike of hikes; track hike.id) {
          <article class="card" [class.selected]="selected?.id === hike.id" (click)="select(hike)">
            <header>
              <h2>{{ hike.title }}</h2>
              <span class="badge">{{ label(statusLabels, hike.status) }}</span>
            </header>
            <p>{{ hike.trailName }} · {{ label(skillLabels, hike.difficulty) }}</p>
            <p class="meta">{{ formatWhen(hike.startDateTime) }} · {{ hike.organizerName }} · {{ hike.remainingSeats }} place(s)</p>
            <a [routerLink]="['/randonnees', hike.id]">Voir la fiche</a>
          </article>
        }
      </div>
      <aside class="card map-card">
        <h2>{{ selected?.title || 'Carte' }}</h2>
        <p class="meta">{{ selected ? selected.trailName : 'Sélectionnez une randonnée' }}</p>
        <app-trail-map [route]="route" [meetingPoint]="meeting"></app-trail-map>
      </aside>
    </div>
  `
})
export class CatalogComponent implements OnInit {
  hikes: HikeSummary[] = [];
  selected: HikeDetail | null = null;
  route: LatLon[] = [];
  meeting: LatLon | null = null;
  trailName = '';
  date = '';
  difficulty = '';
  error = '';
  readonly skills = Object.keys(SKILL_LABELS);
  readonly skillLabels = SKILL_LABELS;
  readonly statusLabels = STATUS_LABELS;
  readonly label = label;
  readonly formatWhen = formatWhen;

  constructor(private readonly api: ApiService) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.error = '';
    this.api.browse({
      trailName: this.trailName.trim() || undefined,
      date: this.date || undefined,
      difficulty: this.difficulty || undefined
    }).subscribe({
      next: (hikes) => {
        this.hikes = hikes;
        if (hikes.length > 0) this.select(hikes[0]);
        else {
          this.selected = null;
          this.route = [];
          this.meeting = null;
        }
      },
      error: (err) => this.error = errorMessage(err)
    });
  }

  select(hike: HikeSummary): void {
    this.api.detail(hike.id).subscribe({
      next: (detail) => {
        this.selected = detail;
        this.route = detail.route;
        this.meeting = point(detail.meetingLatitude, detail.meetingLongitude);
      },
      error: (err) => this.error = errorMessage(err)
    });
  }
}

function point(latitude: number | null, longitude: number | null): LatLon | null {
  if (latitude == null || longitude == null) return null;
  return { latitude, longitude };
}
