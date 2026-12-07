import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { MyRegistration, SKILL_LABELS, STATUS_LABELS, errorMessage, formatWhen, label } from '../core/models';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
    <section class="page-head">
      <p class="eyebrow">Membre</p>
      <h1>Mon profil</h1>
    </section>
    @if (error) { <p class="alert">{{ error }}</p> }
    @if (notice) { <p class="notice">{{ notice }}</p> }
    @if (loaded) {
      <div class="layout">
        <form class="card stack-form" (ngSubmit)="save()">
          <div class="split">
            <label>Prénom <input name="first" [(ngModel)]="firstName" required></label>
            <label>Nom <input name="last" [(ngModel)]="lastName" required></label>
          </div>
          <label>Téléphone <input name="phone" [(ngModel)]="phone" required></label>
          <label>Adresse <input name="address" [(ngModel)]="homeAddress" required></label>
          <div class="split">
            <label>Contact d'urgence <input name="ename" [(ngModel)]="emergencyContactName" required></label>
            <label>Téléphone <input name="ephone" [(ngModel)]="emergencyContactPhone" required></label>
          </div>
          <label>Niveau
            <select name="skill" [(ngModel)]="skillLevel">
              @for (skill of skills; track skill) {
                <option [value]="skill">{{ label(skillLabels, skill) }}</option>
              }
            </select>
          </label>
          <button class="btn btn-primary" type="submit">Enregistrer</button>
        </form>
        <section class="card">
          <h2>Mes inscriptions</h2>
          @if (registrations.length === 0) { <p class="empty">Aucune inscription.</p> }
          <ul class="people">
            @for (item of registrations; track item.hikeId + item.status) {
              <li>
                <a [routerLink]="['/randonnees', item.hikeId]">{{ item.title }}</a>
                <span class="meta">{{ item.trailName }} · {{ formatWhen(item.startDateTime) }}</span>
                <span class="badge">{{ label(statusLabels, item.status) }}</span>
              </li>
            }
          </ul>
        </section>
      </div>
    }
  `
})
export class ProfileComponent implements OnInit {
  firstName = '';
  lastName = '';
  phone = '';
  homeAddress = '';
  emergencyContactName = '';
  emergencyContactPhone = '';
  skillLevel = 'BEGINNER';
  registrations: MyRegistration[] = [];
  loaded = false;
  error = '';
  notice = '';
  readonly skills = Object.keys(SKILL_LABELS);
  readonly skillLabels = SKILL_LABELS;
  readonly statusLabels = STATUS_LABELS;
  readonly label = label;
  readonly formatWhen = formatWhen;

  constructor(private readonly api: ApiService, private readonly auth: AuthService) {}

  ngOnInit(): void {
    this.api.me().subscribe({
      next: (account) => {
        const hiker = account.hiker;
        if (!hiker) {
          this.error = 'Ce compte n\'a pas de profil de randonneur.';
          return;
        }
        this.firstName = hiker.firstName;
        this.lastName = hiker.lastName;
        this.phone = hiker.phone;
        this.homeAddress = hiker.homeAddress;
        this.emergencyContactName = hiker.emergencyContactName;
        this.emergencyContactPhone = hiker.emergencyContactPhone;
        this.skillLevel = hiker.skillLevel;
        this.loaded = true;
      },
      error: (err) => this.error = errorMessage(err)
    });
    this.api.myRegistrations().subscribe({
      next: (items) => this.registrations = items,
      error: () => undefined
    });
  }

  save(): void {
    this.api.updateProfile({
      firstName: this.firstName,
      lastName: this.lastName,
      phone: this.phone,
      homeAddress: this.homeAddress,
      emergencyContactName: this.emergencyContactName,
      emergencyContactPhone: this.emergencyContactPhone,
      skillLevel: this.skillLevel
    }).subscribe({
      next: (account) => {
        this.auth.me.set(account);
        this.notice = 'Profil mis à jour.';
        this.error = '';
      },
      error: (err) => this.error = errorMessage(err)
    });
  }
}
