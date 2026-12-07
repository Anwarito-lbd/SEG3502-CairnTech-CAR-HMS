import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { ApiService } from '../core/api.service';
import { HikeDetail, SKILL_LABELS, STATUS_LABELS, errorMessage, formatWhen, label } from '../core/models';
import { TrailMapComponent } from '../map/trail-map.component';
import { LatLon } from '../map/trail-map.port';

@Component({
  selector: 'app-hike-detail',
  standalone: true,
  imports: [FormsModule, RouterLink, TrailMapComponent],
  template: `
    <a routerLink="/" class="back">← Catalogue</a>
    @if (error) { <p class="alert">{{ error }}</p> }
    @if (notice) { <p class="notice">{{ notice }}</p> }
    @if (hike) {
      <section class="page-head">
        <p class="eyebrow">{{ hike.trailName }}</p>
        <h1>{{ hike.title }}</h1>
        <p>{{ hike.description }}</p>
      </section>
      <div class="layout">
        <article class="card">
          <dl class="facts">
            <div><dt>Organisateur</dt><dd>{{ hike.organizerName }}</dd></div>
            <div><dt>Départ</dt><dd>{{ formatWhen(hike.startDateTime) }}</dd></div>
            <div><dt>Durée</dt><dd>{{ hike.plannedDurationMinutes }} min</dd></div>
            <div><dt>Date limite</dt><dd>{{ formatWhen(hike.registrationDeadline) }}</dd></div>
            <div><dt>Difficulté</dt><dd>{{ label(skillLabels, hike.difficulty) }}</dd></div>
            <div><dt>Places</dt><dd>{{ hike.remainingSeats }} / {{ hike.capacity }}</dd></div>
            <div><dt>Statut</dt><dd>{{ label(statusLabels, hike.status) }}</dd></div>
            <div><dt>Votre inscription</dt><dd>{{ label(statusLabels, hike.viewerRegistration) }}</dd></div>
          </dl>
          @if (auth.hasRole('HIKER') && !hike.viewerRegistration && (hike.status === 'OPEN' || hike.status === 'FULL')) {
            <button class="btn btn-primary" type="button" (click)="signUp()">S'inscrire</button>
          }
          @if (hike.viewerRegistration === 'CONFIRMED' || hike.viewerRegistration === 'WAITLISTED') {
            <button class="btn btn-ghost" type="button" (click)="cancelSignUp()">Annuler mon inscription</button>
          }
          @if (!auth.me()) {
            <p class="meta"><a routerLink="/connexion">Connectez-vous</a> pour vous inscrire.</p>
          }
          @if (hike.canCancelHike) {
            <form class="stack-form" (ngSubmit)="cancelHike()">
              <label>Motif d'annulation de la sortie
                <input name="reason" [(ngModel)]="reason" required>
              </label>
              <button class="btn btn-danger" type="submit">Annuler la randonnée</button>
            </form>
          }
          @if (hike.participants) {
            <h2>Participants</h2>
            <ul class="people">
              @for (person of hike.participants; track $index) {
                <li>{{ person.name }} <span class="badge">{{ label(statusLabels, person.status) }}</span></li>
              }
            </ul>
          }
        </article>
        <aside class="card map-card">
          <h2>Tracé et point de rencontre</h2>
          <app-trail-map [route]="route" [meetingPoint]="meeting"></app-trail-map>
        </aside>
      </div>
    }
  `
})
export class HikeDetailComponent implements OnInit {
  hike: HikeDetail | null = null;
  route: LatLon[] = [];
  meeting: LatLon | null = null;
  reason = '';
  error = '';
  notice = '';
  readonly skillLabels = SKILL_LABELS;
  readonly statusLabels = STATUS_LABELS;
  readonly label = label;
  readonly formatWhen = formatWhen;

  constructor(
    private readonly api: ApiService,
    private readonly routeParams: ActivatedRoute,
    readonly auth: AuthService
  ) {}

  ngOnInit(): void {
    this.reload();
  }

  signUp(): void {
    if (!this.hike) return;
    this.api.signUp(this.hike.id).subscribe({
      next: (result) => {
        this.notice = result.message;
        this.error = '';
        this.reload();
      },
      error: (err) => this.error = errorMessage(err)
    });
  }

  cancelSignUp(): void {
    if (!this.hike) return;
    this.api.cancelSignUp(this.hike.id).subscribe({
      next: () => {
        this.notice = 'Inscription annulée.';
        this.error = '';
        this.reload();
      },
      error: (err) => this.error = errorMessage(err)
    });
  }

  cancelHike(): void {
    if (!this.hike) return;
    this.api.cancelHike(this.hike.id, this.reason).subscribe({
      next: () => {
        this.notice = 'La randonnée est annulée. Les participants sont avisés.';
        this.error = '';
        this.reload();
      },
      error: (err) => this.error = errorMessage(err)
    });
  }

  private reload(): void {
    const id = this.routeParams.snapshot.paramMap.get('id');
    if (!id) return;
    this.api.detail(id).subscribe({
      next: (detail) => {
        this.hike = detail;
        this.route = detail.route;
        this.meeting = detail.meetingLatitude != null && detail.meetingLongitude != null
          ? { latitude: detail.meetingLatitude, longitude: detail.meetingLongitude }
          : null;
      },
      error: (err) => this.error = errorMessage(err)
    });
  }
}
