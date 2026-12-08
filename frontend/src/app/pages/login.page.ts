import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'app-login-page',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div style="max-width:520px;margin:18px auto;">
      <div class="card">
        <h1 style="margin-top:0;font-size:1.45rem;color:#132a1e;">Connexion au Club Cairn (UC10)</h1>
        <p style="color:#475569;font-size:0.9rem;">
          Identifiez-vous pour vous inscrire aux randonnées, gérer votre profil ou organiser des sorties.
        </p>

        @if (errorMsg) {
          <div class="alert alert-error">{{ errorMsg }}</div>
        }

        <form (ngSubmit)="submit()">
          <div class="field">
            <label>Adresse courriel</label>
            <input type="email" name="email" [(ngModel)]="email" required placeholder="exemple@cairn.ca" />
          </div>
          <div class="field">
            <label>Mot de passe</label>
            <input type="password" name="password" [(ngModel)]="password" required placeholder="••••••••" />
          </div>
          <button type="submit" class="btn btn-primary" style="width:100%;margin-top:6px;" [disabled]="loading">
            {{ loading ? 'Connexion en cours...' : 'Se connecter' }}
          </button>
        </form>

        <p style="text-align:center;font-size:0.88rem;margin:14px 0 0 0;">
          Nouveau membre muni d'un code d'invitation ?
          <a routerLink="/register" style="color:#1b4332;font-weight:700;">Créer mon compte randonneur (UC06)</a>
        </p>
      </div>

      <div class="card" style="background:#f8fafc;">
        <h4 style="margin:0 0 8px 0;font-size:0.9rem;">Comptes de démonstration préconfigurés (1 clic)</h4>
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
          <button type="button" class="btn btn-secondary btn-sm" (click)="fill('admin@cairn.ca', 'Admin2026!')">
            Admin (Ava Kami)
          </button>
          <button type="button" class="btn btn-secondary btn-sm" (click)="fill('organisateur@cairn.ca', 'Orga2026!')">
            Organisateur (Éric)
          </button>
          <button type="button" class="btn btn-secondary btn-sm" (click)="fill('randonneur@cairn.ca', 'Hiker2026!')">
            Randonneuse Débutante (Alice)
          </button>
          <button type="button" class="btn btn-secondary btn-sm" (click)="fill('bob@cairn.ca', 'Hiker2026!')">
            Randonneur Intermédiaire (Bob)
          </button>
        </div>
      </div>
    </div>
  `
})
export class LoginPageComponent {
  email = '';
  password = '';
  errorMsg = '';
  loading = false;

  constructor(private readonly auth: AuthService, private readonly router: Router) {}

  fill(email: string, password: string): void {
    this.email = email;
    this.password = password;
    this.errorMsg = '';
  }

  submit(): void {
    this.errorMsg = '';
    this.loading = true;
    this.auth.signIn(this.email, this.password).subscribe({
      next: () => {
        this.loading = false;
        this.router.navigate(['/hikes']);
      },
      error: (err) => {
        this.loading = false;
        this.errorMsg = err.error?.error ?? 'Identifiants invalides.';
      }
    });
  }
}
