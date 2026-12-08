import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import {
  DIFFICULTY_LABELS,
  HikeSummaryDto,
  InvitationDto,
  MemberProfileDto,
  MembershipStatus,
  STATUS_LABELS,
  SkillLevel,
  TrailDto,
  TrailUsageReportDto
} from '../core/models';

@Component({
  selector: 'app-admin-page',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-header">
      <div>
        <h1>Administration du Club Cairn</h1>
        <p>Gestion des adhésions et certifications (UC07), planificateurs (UC02 / UC09), rapports sentiers (UC12) et invitations.</p>
      </div>
      <a href="http://localhost:8025" target="_blank" rel="noopener" class="btn btn-secondary">
        Ouvrir boîte courriel Mailpit (port 8025) ↗
      </a>
    </div>

    @if (feedback) {
      <div class="alert" [class.alert-success]="!isError" [class.alert-error]="isError">{{ feedback }}</div>
    }

    <div class="tabs">
      <button class="tab-btn" [class.active]="tab === 'scheduler'" (click)="tab = 'scheduler'">
        Planificateurs & Actions (UC02 / UC09)
      </button>
      <button class="tab-btn" [class.active]="tab === 'reports'" (click)="tab = 'reports'">
        Rapport d'utilisation des sentiers (UC12)
      </button>
      <button class="tab-btn" [class.active]="tab === 'members'" (click)="tab = 'members'">
        Membres & Certifications (UC07)
      </button>
      <button class="tab-btn" [class.active]="tab === 'invitations'" (click)="tab = 'invitations'">
        Codes d'invitation & Sync CCN
      </button>
    </div>

    @if (tab === 'scheduler') {
      <div class="card">
        <h3 style="margin-top:0;">Déclenchement manuel des tâches planifiées (sans attendre l'échéance réelle)</h3>
        <p style="font-size:0.88rem;color:#475569;">
          Service météo configuré : <code>{{ weatherUrl }}</code>
          (en cas d'URL injoignable, les rappels J-1 sont envoyés sans avertissement météo).
        </p>
        <div style="display:flex;gap:12px;flex-wrap:wrap;margin-bottom:16px;">
          <button class="btn btn-primary" (click)="runCloseDue()">
            Exécuter UC02 — Fermer les randonnées échues
          </button>
          <button class="btn btn-amber" (click)="runSendReminders()">
            Exécuter UC09 — Envoyer les rappels J-1 (randonnées de demain)
          </button>
        </div>

        <table class="data-table">
          <thead>
            <tr>
              <th>Randonnée</th>
              <th>Départ</th>
              <th>Date limite</th>
              <th>Statut</th>
              <th>Rappel J-1</th>
              <th>Actions unitaires</th>
            </tr>
          </thead>
          <tbody>
            @for (h of allHikes; track h.id) {
              <tr>
                <td><strong>{{ h.title }}</strong><br><small>{{ h.trailName }} — {{ h.organizerName }}</small></td>
                <td>{{ h.startDateTime | date:'yyyy-MM-dd HH:mm' }}</td>
                <td>{{ h.registrationDeadline | date:'yyyy-MM-dd HH:mm' }}</td>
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
                <td>{{ h.reminderSentAt ? (h.reminderSentAt | date:'HH:mm') : 'Non envoyé' }}</td>
                <td style="display:flex;gap:6px;flex-wrap:wrap;">
                  @if (h.status === 'OPEN' || h.status === 'FULL') {
                    <button class="btn btn-secondary btn-sm" (click)="closeSingle(h.id)">Fermer (UC02)</button>
                  }
                  @if (h.status !== 'CANCELLED' && h.status !== 'SUSPENDED_NO_LEADER' && !h.reminderSentAt) {
                    <button class="btn btn-amber btn-sm" (click)="remindSingle(h.id)">Rappel J-1 (UC09)</button>
                  }
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    }

    @if (tab === 'reports') {
      <div class="card">
        <h3 style="margin-top:0;">Générer un rapport d'utilisation des sentiers (UC12)</h3>
        <form (ngSubmit)="generateReport()" class="form-grid" style="align-items:end;">
          <div class="field" style="margin-bottom:0;">
            <label>Sentier CCN</label>
            <select name="rt" [(ngModel)]="reportTrailId" required>
              @for (t of trails; track t.nccId) {
                <option [value]="t.nccId">{{ t.name }} ({{ t.nccId }})</option>
              }
            </select>
          </div>
          <div class="field" style="margin-bottom:0;">
            <label>Date de début</label>
            <input type="date" name="rs" [(ngModel)]="reportStart" required />
          </div>
          <div class="field" style="margin-bottom:0;">
            <label>Date de fin</label>
            <input type="date" name="re" [(ngModel)]="reportEnd" required />
          </div>
          <button type="submit" class="btn btn-primary">Générer le rapport</button>
        </form>

        @if (report; as rep) {
          <div style="margin-top:18px;border-top:1px solid #e2e8f0;padding-top:14px;">
            <h4 style="margin:0 0 6px 0;">
              Résultats pour « {{ rep.trailName }} » ({{ rep.startDate }} au {{ rep.endDate }})
            </h4>
            <div class="kpi-grid">
              <div class="kpi-box">
                <div class="kpi-value">{{ rep.totalHikesCount }}</div>
                <div class="kpi-label">Randonnées sur la période</div>
              </div>
              <div class="kpi-box">
                <div class="kpi-value">{{ rep.totalParticipantsCount }}</div>
                <div class="kpi-label">Participants confirmés</div>
              </div>
              <div class="kpi-box">
                <div class="kpi-value">{{ rep.cancelledHikesCount }}</div>
                <div class="kpi-label">Randonnées annulées</div>
              </div>
              <div class="kpi-box">
                <div class="kpi-value">{{ rep.activeOrClosedHikesCount }}</div>
                <div class="kpi-label">Ouvertes / Fermées actives</div>
              </div>
              <div class="kpi-box">
                <div class="kpi-value">{{ rep.suspendedHikesCount }}</div>
                <div class="kpi-label">Suspendues (sans chef)</div>
              </div>
            </div>
          </div>
        }
      </div>
    }

    @if (tab === 'members') {
      <div class="card">
        <h3 style="margin-top:0;">Membres du Club — Statut d'adhésion & Certifications</h3>
        <table class="data-table">
          <thead>
            <tr>
              <th>Membre</th>
              <th>Habileté & Rôles</th>
              <th>Statut d'adhésion</th>
              <th>Certification chef de randonnée</th>
            </tr>
          </thead>
          <tbody>
            @for (m of members; track m.id) {
              <tr>
                <td>
                  <strong>{{ m.fullName }}</strong><br>
                  <small style="color:#64748b;">{{ m.email }} — {{ m.phone }}</small>
                </td>
                <td>
                  <span class="badge badge-diff">{{ diffLabels[m.skillLevel] }}</span><br>
                  <small>{{ m.roles.join(', ') }}</small>
                </td>
                <td>
                  <div style="display:flex;gap:6px;align-items:center;">
                    <select [(ngModel)]="statusEdits[m.id]" style="padding:4px 8px;font-size:0.82rem;">
                      <option value="ACTIVE">ACTIVE</option>
                      <option value="SUSPENDED">SUSPENDED</option>
                      <option value="EXPIRED">EXPIRED</option>
                    </select>
                    <button class="btn btn-secondary btn-sm" (click)="saveMemberStatus(m.id)">Appliquer</button>
                  </div>
                </td>
                <td>
                  @if (m.certification; as c) {
                    <div style="font-size:0.8rem;margin-bottom:4px;">
                      <strong>{{ c.certificationNumber }}</strong> ({{ diffLabels[c.maximumLevel] }}, exp. {{ c.expiresAt }})
                    </div>
                  }
                  <button class="btn btn-primary btn-sm" (click)="openCertModal(m)">
                    {{ m.certification ? 'Renouveler certification' : 'Attribuer certification' }}
                  </button>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>

      @if (certTarget; as target) {
        <div class="card" style="border:2px solid #1b4332;">
          <h3 style="margin-top:0;">Attribuer une certification de chef à {{ target.fullName }} (UC07)</h3>
          <form (ngSubmit)="submitCertification()" class="form-grid" style="align-items:end;">
            <div class="field" style="margin-bottom:0;">
              <label>Numéro de certificat</label>
              <input type="text" name="cn" [(ngModel)]="certNumber" required />
            </div>
            <div class="field" style="margin-bottom:0;">
              <label>Date de délivrance</label>
              <input type="date" name="ci" [(ngModel)]="certIssued" required />
            </div>
            <div class="field" style="margin-bottom:0;">
              <label>Date d'expiration</label>
              <input type="date" name="ce" [(ngModel)]="certExpires" required />
            </div>
            <div class="field" style="margin-bottom:0;">
              <label>Niveau maximal autorisé</label>
              <select name="cl" [(ngModel)]="certLevel">
                <option value="BEGINNER">Débutant (1)</option>
                <option value="INTERMEDIATE">Intermédiaire (2)</option>
                <option value="ADVANCED">Avancé (3)</option>
                <option value="EXPERT">Expert (4)</option>
              </select>
            </div>
            <div style="display:flex;gap:8px;">
              <button type="submit" class="btn btn-primary">Enregistrer</button>
              <button type="button" class="btn btn-secondary" (click)="certTarget = null">Fermer</button>
            </div>
          </form>
        </div>
      }
    }

    @if (tab === 'invitations') {
      <div class="grid-2">
        <div class="card">
          <h3 style="margin-top:0;">Émettre un nouveau code d'invitation</h3>
          <form (ngSubmit)="createInvite()">
            <div class="field">
              <label>Code unique</label>
              <input type="text" name="ic" [(ngModel)]="newInviteCode" required placeholder="CAIRN-2026-INV99" />
            </div>
            <div class="field">
              <label>Courriel du futur membre</label>
              <input type="email" name="ie" [(ngModel)]="newInviteEmail" required placeholder="membre@cairn.ca" />
            </div>
            <button type="submit" class="btn btn-primary">Générer le code</button>
          </form>

          <hr style="margin:18px 0;border:none;border-top:1px solid #e2e8f0;" />
          <h4 style="margin:0 0 8px 0;">Catalogue des sentiers CCN</h4>
          <button class="btn btn-secondary" (click)="syncNcc()">Synchroniser les sentiers CCN maintenant</button>
        </div>

        <div class="card">
          <h3 style="margin-top:0;">Codes d'invitation existants</h3>
          <table class="data-table">
            <thead>
              <tr>
                <th>Code</th>
                <th>Courriel</th>
                <th>Statut</th>
              </tr>
            </thead>
            <tbody>
              @for (inv of invitations; track inv.id) {
                <tr>
                  <td><code>{{ inv.code }}</code></td>
                  <td>{{ inv.email }}</td>
                  <td>
                    <span class="badge" [class.badge-open]="!inv.used" [class.badge-closed]="inv.used">
                      {{ inv.used ? 'Utilisé' : 'Disponible' }}
                    </span>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    }
  `
})
export class AdminPageComponent implements OnInit {
  readonly diffLabels = DIFFICULTY_LABELS;
  readonly statusLabels = STATUS_LABELS;

  tab: 'scheduler' | 'reports' | 'members' | 'invitations' = 'scheduler';
  weatherUrl = '';
  allHikes: HikeSummaryDto[] = [];
  trails: TrailDto[] = [];
  members: MemberProfileDto[] = [];
  invitations: InvitationDto[] = [];
  statusEdits: Record<string, MembershipStatus> = {};

  reportTrailId = 'NCC-GP-62';
  reportStart = '2026-01-01';
  reportEnd = '2027-12-31';
  report: TrailUsageReportDto | null = null;

  certTarget: MemberProfileDto | null = null;
  certNumber = 'CERT-CAIRN-2026-100';
  certIssued = '';
  certExpires = '';
  certLevel: SkillLevel = 'INTERMEDIATE';

  newInviteCode = 'CAIRN-2026-INV10';
  newInviteEmail = 'invite@cairn.ca';

  feedback = '';
  isError = false;

  constructor(private readonly api: ApiService) {}

  ngOnInit(): void {
    const today = new Date();
    this.certIssued = today.toISOString().slice(0, 10);
    const nextYear = new Date(today);
    nextYear.setFullYear(today.getFullYear() + 1);
    this.certExpires = nextYear.toISOString().slice(0, 10);

    const start = new Date(today);
    start.setDate(today.getDate() - 30);
    const end = new Date(today);
    end.setDate(today.getDate() + 30);
    this.reportStart = start.toISOString().slice(0, 10);
    this.reportEnd = end.toISOString().slice(0, 10);

    this.api.getHealth().subscribe((h) => (this.weatherUrl = h.weatherProviderUrl));
    this.reloadAll();
  }

  reloadAll(): void {
    this.api.listManageableHikes().subscribe((list) => (this.allHikes = list));
    this.api.listTrails().subscribe((list) => {
      this.trails = list;
      if (list.length > 0 && !this.reportTrailId) this.reportTrailId = list[0].nccId;
    });
    this.api.listAllMembers().subscribe((list) => {
      this.members = list;
      list.forEach((m) => (this.statusEdits[m.id] = m.membershipStatus));
    });
    this.api.listInvitations().subscribe((list) => (this.invitations = list));
  }

  runCloseDue(): void {
    this.api.triggerCloseDueHikes().subscribe({
      next: (res) => {
        this.showMsg(
          `UC02 exécuté : ${res.closedCount} randonnée(s) échue(s) fermée(s) et listes d'attente expirées.`,
          false
        );
        this.reloadAll();
      },
      error: (err) => this.showMsg(err.error?.error ?? 'Erreur UC02.', true)
    });
  }

  runSendReminders(): void {
    this.api.triggerSendReminders().subscribe({
      next: (res) => {
        const details = res.results
          .map(
            (r) =>
              `${r.emailsSentCount} courriel(s) [alerte météo=${r.weatherWarningIncluded}, météo=${r.weatherForecastSummary ?? 'indisponible ou chef suspendu'}]`
          )
          .join(' ; ');
        this.showMsg(
          `UC09 exécuté sur ${res.processedHikesCount} randonnée(s) J-1. ${details}`,
          false
        );
        this.reloadAll();
      },
      error: (err) => this.showMsg(err.error?.error ?? 'Erreur UC09.', true)
    });
  }

  closeSingle(hikeId: string): void {
    this.api.closeHike(hikeId).subscribe({
      next: () => {
        this.showMsg('Randonnée fermée avec succès (UC02).', false);
        this.reloadAll();
      },
      error: (err) => this.showMsg(err.error?.error ?? 'Refus de fermeture (vérifiez la date limite).', true)
    });
  }

  remindSingle(hikeId: string): void {
    this.api.sendSingleReminder(hikeId).subscribe({
      next: (r) => {
        this.showMsg(
          `Rappel J-1 traité : ${r.emailsSentCount} courriel(s), alerte météo=${r.weatherWarningIncluded} (${r.weatherForecastSummary ?? 'sans prévision / randonnée suspendue'}).`,
          false
        );
        this.reloadAll();
      },
      error: (err) => this.showMsg(err.error?.error ?? 'Refus du rappel (exige J-1).', true)
    });
  }

  generateReport(): void {
    this.api.generateTrailReport(this.reportTrailId, this.reportStart, this.reportEnd).subscribe({
      next: (rep) => {
        this.report = rep;
        this.showMsg(`Rapport généré pour ${rep.trailName}.`, false);
      },
      error: (err) => this.showMsg(err.error?.error ?? 'Erreur de génération du rapport.', true)
    });
  }

  saveMemberStatus(memberId: string): void {
    this.api.updateMemberStatus(memberId, this.statusEdits[memberId]).subscribe({
      next: () => {
        this.showMsg("Statut d'adhésion mis à jour.", false);
        this.reloadAll();
      },
      error: (err) => this.showMsg(err.error?.error ?? 'Erreur de mise à jour.', true)
    });
  }

  openCertModal(m: MemberProfileDto): void {
    this.certTarget = m;
    this.certNumber = `CERT-CAIRN-${new Date().getFullYear()}-${Math.floor(100 + Math.random() * 900)}`;
  }

  submitCertification(): void {
    if (!this.certTarget) return;
    this.api
      .grantCertification(this.certTarget.id, {
        certificateNumber: this.certNumber,
        issueDate: this.certIssued,
        expirationDate: this.certExpires,
        maxOrganizerLevel: this.certLevel
      })
      .subscribe({
        next: () => {
          this.showMsg(`Certification attribuée à ${this.certTarget?.fullName} (rôle HIKE_LEADER activé).`, false);
          this.certTarget = null;
          this.reloadAll();
        },
        error: (err) => this.showMsg(err.error?.error ?? 'Refus de certification.', true)
      });
  }

  createInvite(): void {
    this.api.createInvitation(this.newInviteCode, this.newInviteEmail).subscribe({
      next: () => {
        this.showMsg(`Code d'invitation ${this.newInviteCode} créé.`, false);
        this.reloadAll();
      },
      error: (err) => this.showMsg(err.error?.error ?? 'Erreur de création du code.', true)
    });
  }

  syncNcc(): void {
    this.api.syncTrails().subscribe({
      next: (r) => {
        this.showMsg(`${r.syncedCount} sentiers CCN synchronisés avec succès.`, false);
        this.reloadAll();
      },
      error: (err) => this.showMsg(err.error?.error ?? 'Erreur de synchronisation CCN.', true)
    });
  }

  private showMsg(msg: string, err: boolean): void {
    this.feedback = msg;
    this.isError = err;
  }
}
