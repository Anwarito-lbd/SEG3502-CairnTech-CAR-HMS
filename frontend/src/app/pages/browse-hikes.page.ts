import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import {
  DIFFICULTY_LABELS,
  GeoPointDto,
  HikeDetailDto,
  HikeSummaryDto,
  STATUS_LABELS
} from '../core/models';
import { HikeMapComponent } from '../infrastructure/map/hike-map.component';

@Component({
  selector: 'app-browse-hikes-page',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, HikeMapComponent],
  template: `
    <div class="page-header">
      <div>
        <h1>Randonnées ouvertes du Club Cairn</h1>
        <p>Parcourez les sorties sur les sentiers officiels de la CCN, consultez la carte et inscrivez-vous.</p>
      </div>
      @if (auth.isOrganizer()) {
        <a routerLink="/organizer" class="btn btn-primary">+ Créer une randonnée</a>
      }
    </div>

    @if (feedback) {
      <div class="alert" [class.alert-success]="!isError" [class.alert-error]="isError">{{ feedback }}</div>
    }

    <div class="card">
      <div class="form-grid" style="align-items: end;">
        <div class="field" style="margin-bottom:0;">
          <label>Sentier (nom)</label>
          <input type="text" [(ngModel)]="filterTrail" placeholder="ex. Loups, Pink, Mer Bleue..." (keyup.enter)="loadHikes()" />
        </div>
        <div class="field" style="margin-bottom:0;">
          <label>Date</label>
          <input type="date" [(ngModel)]="filterDate" />
        </div>
        <div class="field" style="margin-bottom:0;">
          <label>Difficulté</label>
          <select [(ngModel)]="filterDifficulty">
            <option value="">Toutes les difficultés</option>
            <option value="BEGINNER">Débutant (1)</option>
            <option value="INTERMEDIATE">Intermédiaire (2)</option>
            <option value="ADVANCED">Avancé (3)</option>
            <option value="EXPERT">Expert (4)</option>
          </select>
        </div>
        @if (auth.isLoggedIn()) {
          <div class="field" style="margin-bottom:0;">
            <label style="display:flex;align-items:center;gap:8px;cursor:pointer;padding-bottom:8px;">
              <input type="checkbox" [(ngModel)]="matchMySkill" (change)="loadHikes()" />
              Adaptées à mon niveau (D ≤ L + 1)
            </label>
          </div>
        }
        <div style="display:flex;gap:8px;">
          <button class="btn btn-primary" (click)="loadHikes()">Rechercher</button>
          <button class="btn btn-secondary" (click)="resetFilters()">Réinitialiser</button>
        </div>
      </div>
    </div>

    <div class="grid-2">
      <div>
        @if (hikes.length === 0) {
          <div class="card">Aucune randonnée ouverte ne correspond aux filtres sélectionnés.</div>
        }
        @for (h of hikes; track h.id) {
          <div class="card" [style.borderColor]="selectedHike?.summary?.id === h.id ? '#1b4332' : '#e2e8f0'"
               [style.borderWidth.px]="selectedHike?.summary?.id === h.id ? 2 : 1">
            <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:10px;">
              <h3 style="margin:0 0 6px 0;color:#132a1e;">{{ h.title }}</h3>
              <span class="badge" [class.badge-open]="h.status === 'OPEN'" [class.badge-full]="h.status === 'FULL'">
                {{ statusLabels[h.status] }}
              </span>
            </div>
            <p style="margin:0 0 10px 0;color:#334155;font-size:0.9rem;">{{ h.description }}</p>
            <div style="font-size:0.85rem;color:#475569;display:grid;grid-template-columns:1fr 1fr;gap:4px 12px;margin-bottom:12px;">
              <div><strong>Sentier :</strong> {{ h.trailName }}</div>
              <div><strong>Difficulté :</strong> <span class="badge badge-diff">{{ diffLabels[h.difficulty] }}</span></div>
              <div><strong>Départ :</strong> {{ h.startDateTime | date:'yyyy-MM-dd HH:mm' }}</div>
              <div><strong>Places restantes :</strong> {{ h.remainingSeats }} / {{ h.capacity }}</div>
              <div><strong>Organisateur :</strong> {{ h.organizerName }}</div>
              <div><strong>Date limite :</strong> {{ h.registrationDeadline | date:'yyyy-MM-dd HH:mm' }}</div>
            </div>
            <div style="display:flex;gap:8px;flex-wrap:wrap;">
              <button class="btn btn-secondary btn-sm" (click)="selectHike(h.id)">
                Voir carte & détails
              </button>
              @if (auth.isLoggedIn()) {
                <button class="btn btn-primary btn-sm" (click)="signUp(h.id)">
                  {{ h.remainingSeats > 0 ? "S'inscrire" : "Rejoindre la liste d'attente" }}
                </button>
              } @else {
                <a routerLink="/login" class="btn btn-secondary btn-sm">Se connecter pour s'inscrire</a>
              }
            </div>
          </div>
        }
      </div>

      <div>
        @if (selectedHike; as d) {
          <div class="card" style="position:sticky;top:76px;">
            <h3 style="margin:0 0 6px 0;">Carte & point de rencontre — {{ d.summary.title }}</h3>
            <p style="margin:0 0 10px 0;font-size:0.86rem;color:#475569;">
              <strong>Sentier :</strong> {{ d.summary.trailName }} ({{ d.summary.trailSector }})<br>
              <strong>Point de rencontre :</strong> {{ d.summary.meetingPointLatitude | number:'1.4-4' }}, {{ d.summary.meetingPointLongitude | number:'1.4-4' }}
              @if (d.summary.parkingInfo) {
                <br><strong>Stationnement CCN :</strong> {{ d.summary.parkingInfo }}
              }
            </p>

            <app-hike-map
              [routePoints]="d.summary.trailRoute"
              [trailLabel]="d.summary.trailName"
              [meetingPoint]="selectedMeetingPoint"
              [meetingLabel]="d.summary.title"
              [height]="330">
            </app-hike-map>

            <div style="margin-top:12px;font-size:0.88rem;display:flex;justify-content:space-between;flex-wrap:wrap;gap:8px;">
              <span><strong>Confirmés :</strong> {{ d.confirmedCount }} / {{ d.summary.capacity }}</span>
              <span><strong>En liste d'attente :</strong> {{ d.waitlistCount }}</span>
              <span><strong>Durée :</strong> {{ d.summary.plannedDurationMinutes }} min</span>
            </div>

            @if (d.myRegistrationStatus) {
              <div class="alert alert-info" style="margin-top:12px;margin-bottom:10px;">
                Votre statut sur cette sortie : <strong>{{ d.myRegistrationStatus }}</strong>
                @if (d.myWaitlistPosition) {
                  (position #{{ d.myWaitlistPosition }} en file FIFO)
                }
              </div>
            }

            <div style="margin-top:12px;display:flex;gap:10px;flex-wrap:wrap;">
              @if (d.canSignUp) {
                <button class="btn btn-primary" (click)="signUp(d.summary.id)">
                  {{ d.summary.remainingSeats > 0 ? "Confirmer mon inscription" : "M'inscrire en liste d'attente" }}
                </button>
              }
              @if (d.canCancelSignUp) {
                <button class="btn btn-danger" (click)="cancelMySignUp(d.summary.id)">
                  Annuler mon inscription
                </button>
              }
            </div>
          </div>
        } @else {
          <div class="card">
            <h3 style="margin-top:0;">Carte interactive de la randonnée</h3>
            <p style="color:#475569;margin-bottom:0;">
              Sélectionnez une randonnée à gauche pour visualiser le tracé officiel du sentier CCN ainsi que le point de rencontre fixé par l'organisateur.
            </p>
          </div>
        }
      </div>
    </div>
  `
})
export class BrowseHikesPageComponent implements OnInit {
  readonly diffLabels = DIFFICULTY_LABELS;
  readonly statusLabels = STATUS_LABELS;

  hikes: HikeSummaryDto[] = [];
  selectedHike: HikeDetailDto | null = null;
  selectedMeetingPoint: GeoPointDto | null = null;

  filterTrail = '';
  filterDate = '';
  filterDifficulty = '';
  matchMySkill = false;

  feedback = '';
  isError = false;

  constructor(private readonly api: ApiService, public readonly auth: AuthService) {}

  ngOnInit(): void {
    this.matchMySkill = this.auth.isLoggedIn();
    this.loadHikes();
  }

  loadHikes(): void {
    this.api
      .browseHikes({
        trailName: this.filterTrail,
        date: this.filterDate,
        difficulty: this.filterDifficulty,
        matchMySkill: this.auth.isLoggedIn() && this.matchMySkill
      })
      .subscribe({
        next: (list) => {
          this.hikes = list;
          if (list.length > 0 && (!this.selectedHike || !list.some((x) => x.id === this.selectedHike?.summary.id))) {
            this.selectHike(list[0].id);
          } else if (this.selectedHike) {
            this.selectHike(this.selectedHike.summary.id);
          }
        },
        error: (err) => this.showMessage(err.error?.error ?? 'Erreur lors du chargement des randonnées.', true)
      });
  }

  resetFilters(): void {
    this.filterTrail = '';
    this.filterDate = '';
    this.filterDifficulty = '';
    this.matchMySkill = false;
    this.loadHikes();
  }

  selectHike(id: string): void {
    this.api.getHikeDetail(id).subscribe({
      next: (detail) => {
        this.selectedHike = detail;
        this.selectedMeetingPoint = {
          latitude: detail.summary.meetingPointLatitude,
          longitude: detail.summary.meetingPointLongitude
        };
      }
    });
  }

  signUp(hikeId: string): void {
    this.api.signUpForHike(hikeId).subscribe({
      next: (res) => {
        this.showMessage(res.message, false);
        this.loadHikes();
        this.selectHike(hikeId);
      },
      error: (err) => this.showMessage(err.error?.error ?? "Inscription refusée.", true)
    });
  }

  cancelMySignUp(hikeId: string): void {
    this.api.cancelSignUp(hikeId).subscribe({
      next: () => {
        this.showMessage('Votre inscription a été annulée avec succès.', false);
        this.loadHikes();
        this.selectHike(hikeId);
      },
      error: (err) => this.showMessage(err.error?.error ?? "Impossible d'annuler l'inscription.", true)
    });
  }

  private showMessage(msg: string, error: boolean): void {
    this.feedback = msg;
    this.isError = error;
  }
}
