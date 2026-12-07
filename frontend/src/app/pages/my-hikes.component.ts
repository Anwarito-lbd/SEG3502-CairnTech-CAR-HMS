import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { HikeSummary, SKILL_LABELS, STATUS_LABELS, errorMessage, formatWhen, label } from '../core/models';

@Component({
  selector: 'app-my-hikes',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
    <section class="page-head">
      <p class="eyebrow">Organisateur</p>
      <h1>Mes sorties</h1>
    </section>
    @if (error) { <p class="alert">{{ error }}</p> }
    @if (notice) { <p class="notice">{{ notice }}</p> }
    <div class="stack">
      @for (hike of hikes; track hike.id) {
        <article class="card">
          <header>
            <h2><a [routerLink]="['/randonnees', hike.id]">{{ hike.title }}</a></h2>
            <span class="badge">{{ label(statusLabels, hike.status) }}</span>
          </header>
          <p class="meta">{{ hike.trailName }} · {{ label(skillLabels, hike.difficulty) }} · {{ formatWhen(hike.startDateTime) }}</p>
          @if (hike.status !== 'CANCELLED' && hike.status !== 'COMPLETED') {
            <form class="inline-form" (ngSubmit)="cancel(hike)">
              <input [name]="'reason-' + hike.id" [(ngModel)]="reasons[hike.id]" placeholder="Motif d'annulation" required>
              <button class="btn btn-danger" type="submit">Annuler</button>
            </form>
          }
        </article>
      }
    </div>
  `
})
export class MyHikesComponent implements OnInit {
  hikes: HikeSummary[] = [];
  reasons: Record<string, string> = {};
  error = '';
  notice = '';
  readonly skillLabels = SKILL_LABELS;
  readonly statusLabels = STATUS_LABELS;
  readonly label = label;
  readonly formatWhen = formatWhen;

  constructor(private readonly api: ApiService) {}

  ngOnInit(): void {
    this.reload();
  }

  cancel(hike: HikeSummary): void {
    this.api.cancelHike(hike.id, this.reasons[hike.id] || '').subscribe({
      next: () => {
        this.notice = `« ${hike.title} » est annulée.`;
        this.error = '';
        this.reload();
      },
      error: (err) => this.error = errorMessage(err)
    });
  }

  private reload(): void {
    this.api.myHikes().subscribe({
      next: (hikes) => this.hikes = hikes,
      error: (err) => this.error = errorMessage(err)
    });
  }
}
