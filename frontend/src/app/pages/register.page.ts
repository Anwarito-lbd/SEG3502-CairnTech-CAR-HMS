import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { SkillLevel } from '../core/models';

@Component({
  selector: 'app-register-page',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div style="max-width:740px;margin:12px auto;">
      <div class="card">
        <h1 style="margin-top:0;font-size:1.45rem;color:#132a1e;">Enregistrement d'un nouveau randonneur (UC06)</h1>
        <p style="color:#475569;font-size:0.9rem;">
          Saisissez le code d'invitation à usage unique remis par l'administration du Club Cairn.
        </p>

        <div class="alert alert-info" style="font-size:0.83rem;">
          Codes de démonstration disponibles :
          <code>CAIRN-2026-NEW1</code> (<code>nouveau.membre&#64;cairn.ca</code>) ou
          <code>CAIRN-2026-MINOR</code> (<code>leo.mineur&#64;cairn.ca</code>, mineur &lt; 18 ans).
        </div>

        @if (errorMsg) {
          <div class="alert alert-error">{{ errorMsg }}</div>
        }
        @if (successMsg) {
          <div class="alert alert-success">
            {{ successMsg }} <a routerLink="/login" style="font-weight:800;margin-left:8px;">Aller à la connexion →</a>
          </div>
        }

        <form (ngSubmit)="submit()">
          <div class="form-grid">
            <div class="field">
              <label>Code d'invitation *</label>
              <input type="text" name="inv" [(ngModel)]="invitationCode" required placeholder="CAIRN-2026-NEW1" />
            </div>
            <div class="field">
              <label>Courriel associé au code *</label>
              <input type="email" name="email" [(ngModel)]="email" required placeholder="nouveau.membre@cairn.ca" />
            </div>
            <div class="field">
              <label>Mot de passe du compte *</label>
              <input type="password" name="pwd" [(ngModel)]="password" required placeholder="Min. 6 caractères" />
            </div>
            <div class="field">
              <label>Niveau d'habileté *</label>
              <select name="skill" [(ngModel)]="skillLevel">
                <option value="BEGINNER">Débutant (1)</option>
                <option value="INTERMEDIATE">Intermédiaire (2)</option>
                <option value="ADVANCED">Avancé (3)</option>
                <option value="EXPERT">Expert (4)</option>
              </select>
            </div>
            <div class="field">
              <label>Prénom *</label>
              <input type="text" name="fn" [(ngModel)]="firstName" required />
            </div>
            <div class="field">
              <label>Nom *</label>
              <input type="text" name="ln" [(ngModel)]="lastName" required />
            </div>
            <div class="field">
              <label>Téléphone *</label>
              <input type="text" name="ph" [(ngModel)]="phone" required placeholder="613-555-0199" />
            </div>
            <div class="field">
              <label>Date de naissance *</label>
              <input type="date" name="dob" [(ngModel)]="dateOfBirth" required />
            </div>
          </div>

          <div class="field">
            <label>Adresse domiciliaire (rue, ville, province, code postal) *</label>
            <input type="text" name="addr" [(ngModel)]="homeAddress" required placeholder="120 Rue Rideau, Ottawa, ON, K1N 5X4" />
          </div>

          <div class="form-grid">
            <div class="field">
              <label>Contact d'urgence (nom complet) *</label>
              <input type="text" name="ecn" [(ngModel)]="emergencyContactName" required />
            </div>
            <div class="field">
              <label>Contact d'urgence (téléphone) *</label>
              <input type="text" name="ecp" [(ngModel)]="emergencyContactPhone" required />
            </div>
          </div>

          <div class="field">
            <label>Nom du tuteur légal (obligatoire si moins de 18 ans)</label>
            <input type="text" name="guardian" [(ngModel)]="legalGuardianName" placeholder="Exigé uniquement pour un randonneur mineur" />
          </div>

          <div class="field" style="margin-top:8px;">
            <label style="display:flex;align-items:center;gap:8px;cursor:pointer;">
              <input type="checkbox" name="waiver" [(ngModel)]="liabilityWaiverAccepted" />
              J'accepte la décharge officielle de responsabilité du Club de randonnée Cairn *
            </label>
          </div>

          <button type="submit" class="btn btn-primary" style="margin-top:8px;">Enregistrer mon profil randonneur</button>
        </form>
      </div>
    </div>
  `
})
export class RegisterPageComponent {
  invitationCode = 'CAIRN-2026-NEW1';
  email = 'nouveau.membre@cairn.ca';
  password = 'Cairn2026!';
  firstName = '';
  lastName = '';
  phone = '';
  homeAddress = '';
  dateOfBirth = '2000-05-15';
  emergencyContactName = '';
  emergencyContactPhone = '';
  skillLevel: SkillLevel = 'BEGINNER';
  liabilityWaiverAccepted = false;
  legalGuardianName = '';

  errorMsg = '';
  successMsg = '';

  constructor(private readonly api: ApiService, private readonly router: Router) {}

  submit(): void {
    this.errorMsg = '';
    this.successMsg = '';
    this.api
      .registerMember({
        invitationCode: this.invitationCode.trim(),
        email: this.email.trim(),
        password: this.password,
        firstName: this.firstName,
        lastName: this.lastName,
        phone: this.phone,
        homeAddress: this.homeAddress,
        dateOfBirth: this.dateOfBirth,
        emergencyContactName: this.emergencyContactName,
        emergencyContactPhone: this.emergencyContactPhone,
        skillLevel: this.skillLevel,
        liabilityWaiverAccepted: this.liabilityWaiverAccepted,
        legalGuardianName: this.legalGuardianName.trim() || null
      })
      .subscribe({
        next: () => {
          this.successMsg = 'Compte randonneur créé avec adhésion ACTIVE ! Vous pouvez maintenant vous connecter.';
          setTimeout(() => this.router.navigate(['/login']), 1800);
        },
        error: (err) => {
          this.errorMsg = err.error?.error ?? "Échec de l'enregistrement.";
        }
      });
  }
}
