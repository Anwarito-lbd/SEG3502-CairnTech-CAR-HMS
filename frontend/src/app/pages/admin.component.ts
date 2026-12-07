import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import {
  HikeSummary,
  HikerAdmin,
  SKILL_LABELS,
  STATUS_LABELS,
  TrailReport,
  TrailView,
  errorMessage,
  formatWhen,
  label
} from '../core/models';

@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
    <section class="page-head">
      <p class="eyebrow">Administration</p>
      <h1>Club Cairn</h1>
      <p>Fermeture, rappels, adhésions, certifications et rapport d'utilisation. Le planificateur fait la même chose tout seul.</p>
    </section>
    @if (error) { <p class="alert">{{ error }}</p> }
    @if (notice) { <p class="notice">{{ notice }}</p> }

    <section class="card">
      <h2>Planificateur</h2>
      <div class="actions">
        <button class="btn btn-primary" type="button" (click)="closeDue()">Fermer les randonnées échues</button>
        <button class="btn btn-primary" type="button" (click)="sendReminders()">Envoyer les rappels J-1</button>
      </div>
    </section>

    <section class="card">
      <h2>Service météo</h2>
      <p class="meta">Adresse actuelle : {{ weatherUrl || '…' }}</p>
      <div class="actions">
        <button class="btn btn-danger" type="button" (click)="breakWeather()">Simuler une panne</button>
        <button class="btn btn-ghost" type="button" (click)="resetWeather()">Rétablir Open-Meteo</button>
      </div>
    </section>

    <section class="card">
      <h2>Randonnées</h2>
      <table>
        <thead>
          <tr><th>Sortie</th><th>Début</th><th>Limite</th><th>Statut</th><th></th></tr>
        </thead>
        <tbody>
          @for (hike of hikes; track hike.id) {
            <tr>
              <td><a [routerLink]="['/randonnees', hike.id]">{{ hike.title }}</a></td>
              <td>{{ formatWhen(hike.startDateTime) }}</td>
              <td>{{ formatWhen(hike.registrationDeadline) }}</td>
              <td>{{ label(statusLabels, hike.status) }}</td>
              <td class="actions">
                @if (hike.status === 'OPEN' || hike.status === 'FULL') {
                  <button class="btn btn-ghost" type="button" (click)="closeOne(hike)">Fermer</button>
                }
                @if (hike.status !== 'CANCELLED' && !hike.reminderSent) {
                  <button class="btn btn-ghost" type="button" (click)="remindOne(hike)">Rappel</button>
                }
              </td>
            </tr>
          }
        </tbody>
      </table>
    </section>

    <section class="card">
      <h2>Rapport d'utilisation</h2>
      <form class="inline-form" (ngSubmit)="reportRun()">
        <select name="trail" [(ngModel)]="reportTrail" required>
          @for (trail of trails; track trail.id) {
            <option [value]="trail.id">{{ trail.name }}</option>
          }
        </select>
        <input name="from" type="date" [(ngModel)]="periodStart" required>
        <input name="to" type="date" [(ngModel)]="periodEnd" required>
        <button class="btn btn-primary" type="submit">Générer</button>
      </form>
      @if (report) {
        <dl class="facts">
          <div><dt>Sentier</dt><dd>{{ report.trailName }}</dd></div>
          <div><dt>Période</dt><dd>{{ report.periodStart }} → {{ report.periodEnd }}</dd></div>
          <div><dt>Randonnées planifiées</dt><dd>{{ report.plannedHikes }}</dd></div>
          <div><dt>Participants confirmés</dt><dd>{{ report.totalParticipants }}</dd></div>
          <div><dt>Randonnées annulées</dt><dd>{{ report.cancelledHikes }}</dd></div>
        </dl>
      }
    </section>

    <section class="card">
      <h2>Membres</h2>
      @for (hiker of hikers; track hiker.id) {
        <article class="member">
          <header>
            <strong>{{ hiker.firstName }} {{ hiker.lastName }}</strong>
            <span class="meta">{{ hiker.email }} · {{ label(skillLabels, hiker.skillLevel) }} · {{ label(statusLabels, hiker.membershipStatus) }}</span>
          </header>
          <p class="meta">Urgence : {{ hiker.emergencyContactName }} {{ hiker.emergencyContactPhone }}
            @if (hiker.certificateNumber) {
              · Certificat {{ hiker.certificateNumber }} jusqu'au {{ hiker.certificationExpiresOn }} ({{ label(skillLabels, hiker.maxOrganizerLevel) }})
            }
          </p>
          <div class="actions">
            <select [name]="'status-' + hiker.id" [(ngModel)]="statuses[hiker.id]">
              <option value="ACTIVE">Active</option>
              <option value="EXPIRED">Expirée</option>
              <option value="SUSPENDED">Suspendue</option>
            </select>
            <button class="btn btn-ghost" type="button" (click)="saveStatus(hiker)">Adhésion</button>
          </div>
          <form class="inline-form" (ngSubmit)="certify(hiker)">
            <input [name]="'num-' + hiker.id" [(ngModel)]="certs[hiker.id].number" placeholder="N° certificat" required>
            <input [name]="'issue-' + hiker.id" type="date" [(ngModel)]="certs[hiker.id].issue" required>
            <input [name]="'exp-' + hiker.id" type="date" [(ngModel)]="certs[hiker.id].expiration" required>
            <select [name]="'lvl-' + hiker.id" [(ngModel)]="certs[hiker.id].level">
              @for (skill of skillKeys; track skill) {
                <option [value]="skill">{{ label(skillLabels, skill) }}</option>
              }
            </select>
            <button class="btn btn-primary" type="submit">Certifier</button>
          </form>
        </article>
      }
    </section>
  `
})
export class AdminComponent implements OnInit {
  hikes: HikeSummary[] = [];
  hikers: HikerAdmin[] = [];
  trails: TrailView[] = [];
  statuses: Record<string, string> = {};
  certs: Record<string, { number: string; issue: string; expiration: string; level: string }> = {};
  weatherUrl = '';
  reportTrail = '';
  periodStart = '';
  periodEnd = '';
  report: TrailReport | null = null;
  error = '';
  notice = '';
  readonly skillLabels = SKILL_LABELS;
  readonly statusLabels = STATUS_LABELS;
  readonly skillKeys = Object.keys(SKILL_LABELS);
  readonly label = label;
  readonly formatWhen = formatWhen;

  constructor(private readonly api: ApiService) {}

  ngOnInit(): void {
    this.refresh();
    this.api.trails().subscribe({
      next: (trails) => {
        this.trails = trails;
        if (trails.length > 0) this.reportTrail = trails[0].id;
      },
      error: (err) => this.error = errorMessage(err)
    });
    this.api.weather().subscribe({
      next: (weather) => this.weatherUrl = weather.baseUrl,
      error: (err) => this.error = errorMessage(err)
    });
    const today = new Date();
    const start = new Date(today);
    start.setDate(today.getDate() - 2);
    const end = new Date(today);
    end.setDate(today.getDate() + 20);
    this.periodStart = start.toISOString().slice(0, 10);
    this.periodEnd = end.toISOString().slice(0, 10);
  }

  closeDue(): void {
    this.api.closeDue().subscribe({
      next: (batch) => {
        this.notice = `${batch.closedHikeIds.length} randonnée(s) fermée(s).`;
        this.error = batch.failures.join(' ');
        this.refresh();
      },
      error: (err) => this.error = errorMessage(err)
    });
  }

  sendReminders(): void {
    this.api.sendReminders().subscribe({
      next: (batch) => {
        const warnings = batch.results.filter((item) => item.weatherWarningIncluded).length;
        this.notice = `${batch.results.length} rappel(s), dont ${warnings} avec alerte météo.`;
        this.error = batch.failures.join(' ');
        this.refresh();
      },
      error: (err) => this.error = errorMessage(err)
    });
  }

  closeOne(hike: HikeSummary): void {
    this.api.closeHike(hike.id).subscribe({
      next: () => {
        this.notice = `« ${hike.title} » est fermée.`;
        this.error = '';
        this.refresh();
      },
      error: (err) => this.error = errorMessage(err)
    });
  }

  remindOne(hike: HikeSummary): void {
    this.api.remindHike(hike.id).subscribe({
      next: (result) => {
        this.notice = result.weatherWarningIncluded
          ? `Rappel envoyé avec alerte : ${result.weatherForecastSummary}`
          : `Rappel envoyé sans alerte météo (${result.emailsSentCount} courriel(s)).`;
        this.error = '';
        this.refresh();
      },
      error: (err) => this.error = errorMessage(err)
    });
  }

  breakWeather(): void {
    this.api.setWeather('http://127.0.0.1:9/forecast').subscribe({
      next: (weather) => {
        this.weatherUrl = weather.baseUrl;
        this.notice = 'Le service météo pointe vers une adresse injoignable.';
      },
      error: (err) => this.error = errorMessage(err)
    });
  }

  resetWeather(): void {
    this.api.resetWeather().subscribe({
      next: (weather) => {
        this.weatherUrl = weather.baseUrl;
        this.notice = 'Open-Meteo est rétabli.';
      },
      error: (err) => this.error = errorMessage(err)
    });
  }

  reportRun(): void {
    this.api.report(this.reportTrail, this.periodStart, this.periodEnd).subscribe({
      next: (report) => {
        this.report = report;
        this.error = '';
      },
      error: (err) => this.error = errorMessage(err)
    });
  }

  saveStatus(hiker: HikerAdmin): void {
    this.api.membership(hiker.id, this.statuses[hiker.id]).subscribe({
      next: () => {
        this.notice = `Adhésion de ${hiker.firstName} mise à jour.`;
        this.refresh();
      },
      error: (err) => this.error = errorMessage(err)
    });
  }

  certify(hiker: HikerAdmin): void {
    const cert = this.certs[hiker.id];
    this.api.certification(hiker.id, {
      certificateNumber: cert.number,
      issueDate: cert.issue,
      expirationDate: cert.expiration,
      maxOrganizerLevel: cert.level
    }).subscribe({
      next: () => {
        this.notice = `${hiker.firstName} est maintenant organisateur.`;
        this.refresh();
      },
      error: (err) => this.error = errorMessage(err)
    });
  }

  private refresh(): void {
    this.api.adminHikes().subscribe({
      next: (hikes) => this.hikes = hikes,
      error: (err) => this.error = errorMessage(err)
    });
    this.api.hikers().subscribe({
      next: (hikers) => {
        this.hikers = hikers;
        hikers.forEach((hiker) => {
          this.statuses[hiker.id] = hiker.membershipStatus;
          this.certs[hiker.id] ??= { number: '', issue: '2026-01-15', expiration: '2030-12-31', level: 'ADVANCED' };
        });
      },
      error: (err) => this.error = errorMessage(err)
    });
  }
}
