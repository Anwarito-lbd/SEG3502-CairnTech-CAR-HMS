import { Injectable, computed, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { AuthSessionDto } from './models';

const STORAGE_KEY = 'carhms_auth_session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly sessionSignal = signal<AuthSessionDto | null>(this.loadStoredSession());

  readonly session = this.sessionSignal.asReadonly();
  readonly isLoggedIn = computed(() => this.sessionSignal() !== null);
  readonly isAdmin = computed(() => this.sessionSignal()?.roles?.includes('ADMIN') ?? false);
  readonly isOrganizer = computed(() => {
    const roles = this.sessionSignal()?.roles ?? [];
    return roles.includes('HIKE_LEADER') || roles.includes('ADMIN');
  });

  constructor(private readonly http: HttpClient, private readonly router: Router) {}

  get token(): string | null {
    return this.sessionSignal()?.token ?? null;
  }

  signIn(email: string, password: string): Observable<AuthSessionDto> {
    return this.http.post<AuthSessionDto>('/api/auth/signin', { email, password }).pipe(
      tap((session) => this.saveSession(session))
    );
  }

  refreshSession(): void {
    if (!this.token) return;
    this.http.get<AuthSessionDto>('/api/auth/me').subscribe({
      next: (s) => this.saveSession(s),
      error: () => this.clearLocalSession()
    });
  }

  signOut(): void {
    if (this.token) {
      this.http.post('/api/auth/signout', {}).subscribe({
        complete: () => {
          this.clearLocalSession();
          this.router.navigate(['/login']);
        },
        error: () => {
          this.clearLocalSession();
          this.router.navigate(['/login']);
        }
      });
    } else {
      this.clearLocalSession();
      this.router.navigate(['/login']);
    }
  }

  clearLocalSession(): void {
    localStorage.removeItem(STORAGE_KEY);
    this.sessionSignal.set(null);
  }

  private saveSession(session: AuthSessionDto): void {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    this.sessionSignal.set(session);
  }

  private loadStoredSession(): AuthSessionDto | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as AuthSessionDto) : null;
    } catch {
      return null;
    }
  }
}
