import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';
import { DIFFICULTY_LABELS } from './core/models';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <header class="topbar">
      <div class="topbar-inner">
        <a routerLink="/hikes" class="brand">
          <span>
            CAR-HMS · Club Cairn
            <span class="brand-sub">Randonnées Ottawa-Gatineau · Sentiers CCN</span>
          </span>
        </a>

        <nav class="nav-links">
          <a routerLink="/hikes" routerLinkActive="active">Randonnées (UC05)</a>
          <a routerLink="/trails" routerLinkActive="active">Sentiers CCN</a>
          @if (auth.isLoggedIn()) {
            <a routerLink="/profile" routerLinkActive="active">Mon profil & inscriptions</a>
          }
          @if (auth.isOrganizer()) {
            <a routerLink="/organizer" routerLinkActive="active">Organiser (UC01)</a>
          }
          @if (auth.isAdmin()) {
            <a routerLink="/admin" routerLinkActive="active">Administration</a>
          }
        </nav>

        <div>
          @if (auth.session(); as s) {
            <div class="user-pill">
              <span>
                <strong>{{ s.fullName }}</strong>
                <small style="opacity:0.85;"> · {{ diffLabels[s.skillLevel] }}</small>
              </span>
              <button class="btn btn-secondary btn-sm" (click)="auth.signOut()">
                Déconnexion (UC11)
              </button>
            </div>
          } @else {
            <div style="display:flex;gap:8px;">
              <a routerLink="/register" class="btn btn-secondary btn-sm">S'enregistrer (UC06)</a>
              <a routerLink="/login" class="btn btn-amber btn-sm">Connexion (UC10)</a>
            </div>
          }
        </div>
      </div>
    </header>

    <main class="container">
      <router-outlet></router-outlet>
    </main>
  `
})
export class AppComponent {
  readonly diffLabels = DIFFICULTY_LABELS;
  constructor(public readonly auth: AuthService) {}
}
