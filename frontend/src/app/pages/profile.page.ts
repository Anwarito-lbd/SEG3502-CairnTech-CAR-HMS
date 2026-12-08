import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import {
  DIFFICULTY_LABELS,
  MemberProfileDto,
  MyRegistrationDto,
  STATUS_LABELS,
  SkillLevel
} from '../core/models';

@Component({
  selector: 'app-profile-page',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-header">
      <div>
        <h1>Mon profil & mes inscriptions (UC07 / UC04)</h1>
        <p>Mettez à jour vos coordonnées et gérez vos réservations actives.</p>
      </div>
    </div>

    @if (feedback) {
      <div class="alert" [class.alert-success]="!isError" [class.alert-error]="isError">{{ feedback }}</div>
    }

    <div class="grid-2">
      <div class="card">
        <h3 style="margin-top:0;">Informations personnelles</h3>
        @if (profile; as p) {
          <div style="margin-bottom:12px;font-size:0.86rem;color:#475569;">
            <strong>Courriel :</strong> {{ p.email }} —
            <strong>Adhésion :</strong> <span class="badge badge-open">{{ p.membershipStatus }}</span>
            @if (p.certification; as c) {
              <div style="margin-top:4px;">
                <strong>Certification chef :</strong> {{ c.certificationNumber }}
                (niveau max {{ diffLabels[c.maximumLevel] }}, valide jusqu'au {{ c.expiresAt }})
              </div>
            }
          </div>

          <form (ngSubmit)="saveProfile()">
            <div class="form-grid">
              <div class="field">
                <label>Prénom</label>
                <input type="text" name="fn" [(ngModel)]="firstName" required />
              </div>
              <div class="field">
                <label>Nom</label>
                <input type="text" name="ln" [(ngModel)]="lastName" required />
              </div>
              <div class="field">
                <label>Téléphone</label>
                <input type="text" name="ph" [(ngModel)]="phone" required />
              </div>
              <div class="field">
                <label>Niveau d'habileté</label>
                <select name="sk" [(ngModel)]="skillLevel">
                  <option value="BEGINNER">Débutant (1)</option>
                  <option value="INTERMEDIATE">Intermédiaire (2)</option>
                  <option value="ADVANCED">Avancé (3)</option>
                  <option value="EXPERT">Expert (4)</option>
                </select>
              </div>
            </div>
            <div class="field">
              <label>Adresse domiciliaire</label>
              <input type="text" name="ad" [(ngModel)]="homeAddress" required />
            </div>
            <div class="form-grid">
              <div class="field">
                <label>Contact d'urgence (nom)</label>
                <input type="text" name="en" [(ngModel)]="emergencyContactName" required />
              </div>
              <div class="field">
                <label>Contact d'urgence (téléphone)</label>
                <input type="text" name="ep" [(ngModel)]="emergencyContactPhone" required />
              </div>
            </div>
            <button type="submit" class="btn btn-primary">Enregistrer mes modifications</button>
          </form>
        }
      </div>

      <div class="card">
        <h3 style="margin-top:0;">Mes inscriptions aux randonnées</h3>
        @if (registrations.length === 0) {
          <p style="color:#64748b;">Vous n'avez aucune inscription enregistrée.</p>
        } @else {
          <table class="data-table">
            <thead>
              <tr>
                <th>Randonnée</th>
                <th>Départ</th>
                <th>Statut</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              @for (r of registrations; track r.registrationId) {
                <tr>
                  <td>
                    <strong>{{ r.hikeTitle }}</strong><br>
                    <small style="color:#64748b;">{{ r.trailName }} ({{ diffLabels[r.difficulty] }})</small>
                  </td>
                  <td>{{ r.startDateTime | date:'yyyy-MM-dd HH:mm' }}</td>
                  <td>
                    <span class="badge"
                          [class.badge-open]="r.registrationStatus === 'CONFIRMED'"
                          [class.badge-full]="r.registrationStatus === 'WAITLISTED'"
                          [class.badge-cancelled]="r.registrationStatus === 'CANCELLED' || r.registrationStatus === 'WAITLIST_EXPIRED'">
                      {{ r.registrationStatus }}
                      @if (r.waitlistPosition) { (#{{ r.waitlistPosition }}) }
                    </span>
                    <br><small style="color:#64748b;">Sortie : {{ statusLabels[r.hikeStatus] }}</small>
                  </td>
                  <td>
                    @if ((r.registrationStatus === 'CONFIRMED' || r.registrationStatus === 'WAITLISTED') && (r.hikeStatus === 'OPEN' || r.hikeStatus === 'FULL')) {
                      <button class="btn btn-danger btn-sm" (click)="cancel(r.hikeId)">Annuler</button>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        }
      </div>
    </div>
  `
})
export class ProfilePageComponent implements OnInit {
  readonly diffLabels = DIFFICULTY_LABELS;
  readonly statusLabels = STATUS_LABELS;

  profile: MemberProfileDto | null = null;
  registrations: MyRegistrationDto[] = [];

  firstName = '';
  lastName = '';
  phone = '';
  homeAddress = '';
  emergencyContactName = '';
  emergencyContactPhone = '';
  skillLevel: SkillLevel = 'BEGINNER';

  feedback = '';
  isError = false;

  constructor(private readonly api: ApiService, private readonly auth: AuthService) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.api.getMyProfile().subscribe((p) => {
      this.profile = p;
      this.firstName = p.firstName;
      this.lastName = p.lastName;
      this.phone = p.phone;
      this.homeAddress = p.homeAddress;
      this.emergencyContactName = p.emergencyContactName;
      this.emergencyContactPhone = p.emergencyContactPhone;
      this.skillLevel = p.skillLevel;
    });
    this.api.listMyRegistrations().subscribe((list) => (this.registrations = list));
  }

  saveProfile(): void {
    this.api
      .updateMyProfile({
        firstName: this.firstName,
        lastName: this.lastName,
        phone: this.phone,
        homeAddress: this.homeAddress,
        emergencyContactName: this.emergencyContactName,
        emergencyContactPhone: this.emergencyContactPhone,
        skillLevel: this.skillLevel
      })
      .subscribe({
        next: () => {
          this.feedback = 'Profil mis à jour avec succès. (Les inscriptions existantes sont conservées.)';
          this.isError = false;
          this.auth.refreshSession();
          this.load();
        },
        error: (err) => {
          this.feedback = err.error?.error ?? 'Erreur lors de la mise à jour.';
          this.isError = true;
        }
      });
  }

  cancel(hikeId: string): void {
    this.api.cancelSignUp(hikeId).subscribe({
      next: () => {
        this.feedback = 'Inscription annulée (promotion FIFO effectuée automatiquement le cas échéant).';
        this.isError = false;
        this.load();
      },
      error: (err) => {
        this.feedback = err.error?.error ?? "Refus d'annulation.";
        this.isError = true;
      }
    });
  }
}
