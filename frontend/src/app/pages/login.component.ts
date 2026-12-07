import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { errorMessage } from '../core/models';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
    <section class="narrow card">
      <p class="eyebrow">Compte du club</p>
      <h1>Se connecter</h1>
      <form (ngSubmit)="submit()">
        <label>Courriel <input name="email" type="email" [(ngModel)]="email" required autocomplete="username"></label>
        <label>Mot de passe <input name="password" type="password" [(ngModel)]="password" required autocomplete="current-password"></label>
        @if (error) { <p class="alert">{{ error }}</p> }
        <button class="btn btn-primary" type="submit">Entrer</button>
      </form>
      <p class="meta">Pas encore de compte ? <a routerLink="/inscription">S'inscrire avec un code d'invitation</a>.</p>
    </section>
  `
})
export class LoginComponent {
  email = '';
  password = '';
  error = '';

  constructor(private readonly auth: AuthService, private readonly router: Router) {}

  submit(): void {
    this.auth.login(this.email, this.password).subscribe({
      next: () => this.router.navigateByUrl('/'),
      error: (err) => this.error = errorMessage(err)
    });
  }
}
