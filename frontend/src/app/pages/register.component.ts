import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { SKILL_LABELS, errorMessage, label } from '../core/models';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
    <section class="narrow card">
      <p class="eyebrow">Nouveau membre</p>
      <h1>S'enregistrer</h1>
      <p>Le code d'invitation est lié au courriel déclaré auprès du club.</p>
      <form (ngSubmit)="submit()">
        <label>Code d'invitation <input name="code" [(ngModel)]="invitationCode" required></label>
        <label>Courriel <input name="email" type="email" [(ngModel)]="email" required></label>
        <label>Mot de passe <input name="password" type="password" [(ngModel)]="password" required minlength="8"></label>
        <div class="split">
          <label>Prénom <input name="first" [(ngModel)]="firstName" required></label>
          <label>Nom <input name="last" [(ngModel)]="lastName" required></label>
        </div>
        <label>Téléphone <input name="phone" [(ngModel)]="phone" required></label>
        <label>Adresse <input name="address" [(ngModel)]="homeAddress" required></label>
        <label>Date de naissance <input name="dob" type="date" [(ngModel)]="dateOfBirth" required></label>
        @if (minor) {
          <label>Tuteur légal <input name="guardian" [(ngModel)]="legalGuardianName" required></label>
        }
        <div class="split">
          <label>Contact d'urgence <input name="ename" [(ngModel)]="emergencyContactName" required></label>
          <label>Téléphone d'urgence <input name="ephone" [(ngModel)]="emergencyContactPhone" required></label>
        </div>
        <label>Niveau
          <select name="skill" [(ngModel)]="skillLevel">
            @for (skill of skills; track skill) {
              <option [value]="skill">{{ label(skillLabels, skill) }}</option>
            }
          </select>
        </label>
        <label class="check"><input type="checkbox" name="waiver" [(ngModel)]="liabilityWaiverAccepted"> J'accepte la décharge de responsabilité</label>
        @if (error) { <p class="alert">{{ error }}</p> }
        <button class="btn btn-primary" type="submit">Créer mon compte</button>
      </form>
      <p class="meta">Déjà membre ? <a routerLink="/connexion">Se connecter</a>.</p>
    </section>
  `
})
export class RegisterComponent {
  invitationCode = '';
  email = '';
  password = '';
  firstName = '';
  lastName = '';
  phone = '';
  homeAddress = '';
  dateOfBirth = '';
  legalGuardianName = '';
  emergencyContactName = '';
  emergencyContactPhone = '';
  skillLevel = 'BEGINNER';
  liabilityWaiverAccepted = false;
  error = '';
  readonly skills = Object.keys(SKILL_LABELS);
  readonly skillLabels = SKILL_LABELS;
  readonly label = label;

  constructor(private readonly auth: AuthService, private readonly router: Router) {}

  get minor(): boolean {
    if (!this.dateOfBirth) return false;
    const birth = new Date(this.dateOfBirth + 'T00:00:00');
    const today = new Date();
    let age = today.getFullYear() - birth.getFullYear();
    const month = today.getMonth() - birth.getMonth();
    if (month < 0 || (month === 0 && today.getDate() < birth.getDate())) age -= 1;
    return age < 18;
  }

  submit(): void {
    this.auth.register({
      invitationCode: this.invitationCode,
      email: this.email,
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
      legalGuardianName: this.minor ? this.legalGuardianName : null
    }).subscribe({
      next: () => this.router.navigateByUrl('/'),
      error: (err) => this.error = errorMessage(err)
    });
  }
}
