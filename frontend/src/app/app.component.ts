import { Component } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <header class="topbar">
      <a class="brand" routerLink="/">
        <svg viewBox="0 0 48 48" aria-hidden="true">
          <rect x="8" y="34" width="32" height="6" rx="1" fill="#c46b2c"/>
          <rect x="12" y="26" width="24" height="6" rx="1" fill="#d7d2c8"/>
          <rect x="16" y="18" width="16" height="6" rx="1" fill="#8ea18f"/>
          <rect x="20" y="11" width="8" height="5" rx="1" fill="#1f4d3a"/>
        </svg>
        <span>Cairn <small>CAR-HMS</small></span>
      </a>
      <nav>
        <a routerLink="/" routerLinkActive="active" [routerLinkActiveOptions]="{exact: true}">Randonnées</a>
        @if (auth.hasRole('HIKE_LEADER')) {
          <a routerLink="/randonnees/nouvelle" routerLinkActive="active">Créer</a>
          <a routerLink="/mes-randonnees" routerLinkActive="active">Mes sorties</a>
        }
        @if (auth.hasRole('HIKER')) {
          <a routerLink="/profil" routerLinkActive="active">Profil</a>
        }
        @if (auth.hasRole('ADMIN')) {
          <a routerLink="/administration" routerLinkActive="active">Administration</a>
        }
      </nav>
      <div class="session">
        @if (auth.me(); as me) {
          <span class="who">{{ me.displayName }}</span>
          <button type="button" class="btn btn-ghost" (click)="logout()">Se déconnecter</button>
        } @else {
          <a class="btn btn-ghost" routerLink="/inscription">S'inscrire</a>
          <a class="btn btn-primary" routerLink="/connexion">Se connecter</a>
        }
      </div>
    </header>
    <main>
      <router-outlet></router-outlet>
    </main>
  `
})
export class AppComponent {
  constructor(readonly auth: AuthService, private readonly router: Router) {}

  logout(): void {
    this.auth.logout().subscribe(() => this.router.navigateByUrl('/'));
  }
}
